package cn.tripcrm.cms.server.common.concurrent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.Semaphore;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.StructuredTaskScope.Joiner;
import java.util.concurrent.StructuredTaskScope.Subtask;

/**
 * 基于 Java 25 预览特性 {@link StructuredTaskScope}（JEP 505）与虚拟线程的有界扇出工具。
 *
 * <p>工程约束：
 * <ul>
 *   <li>全库仅在此类内部直接依赖预览 API {@code StructuredTaskScope}，以便后续 JDK 正式定稿时单点升级；</li>
 *   <li>子任务运行在独立的命名虚拟线程上，<strong>不会</strong>自动继承 Spring {@code ThreadLocal}
 *       （请求上下文、安全上下文、LocaleContext、SiteContext），调用方必须提前提取所需值后显式传入；</li>
 *   <li>调用方在进入扇出前绝不能持有父线程 {@code @Transactional} 数据库连接，否则大并发下会与子任务互相耗尽连接池；</li>
 *   <li>采用 {@link Joiner#awaitAll()}，单个子任务异常不会拖垮同批兄弟任务；仅在超时或父线程中断时取消未完成子任务。</li>
 * </ul>
 */
public final class BoundedFanOut {

	private BoundedFanOut() {
	}

	/** 单个子任务的隔离结果：成功值、失败异常或超过整批截止时间。 */
	public sealed interface Outcome<T> permits Outcome.Succeeded, Outcome.Failed, Outcome.TimedOut {

		record Succeeded<T>(T value) implements Outcome<T> {
		}

		record Failed<T>(Throwable cause) implements Outcome<T> {
		}

		record TimedOut<T>() implements Outcome<T> {
		}
	}

	public static <T> List<Outcome<T>> runAll(String scopeName, List<? extends Callable<T>> tasks,
			Duration timeout) throws InterruptedException {
		return runAll(scopeName, tasks, timeout, null);
	}

	public static <T> List<Outcome<T>> runAll(String scopeName, List<? extends Callable<T>> tasks,
			Duration timeout, Semaphore concurrencyPermits) throws InterruptedException {
		Objects.requireNonNull(scopeName, "scopeName");
		Objects.requireNonNull(tasks, "tasks");
		Objects.requireNonNull(timeout, "timeout");
		if (timeout.isZero() || timeout.isNegative()) {
			throw new IllegalArgumentException("fan-out timeout must be positive");
		}
		if (tasks.isEmpty()) {
			return List.of();
		}

		var threadFactory = Thread.ofVirtual().name(scopeName + "-", 0).factory();
		List<Subtask<T>> subtasks = new ArrayList<>(tasks.size());
		try (var scope = StructuredTaskScope.open(Joiner.<T>awaitAll(),
				config -> config.withName(scopeName)
						.withThreadFactory(threadFactory)
						.withTimeout(timeout))) {
			for (Callable<T> task : tasks) {
				Objects.requireNonNull(task, "task");
				subtasks.add(scope.fork(guarded(task, concurrencyPermits)));
			}
			try {
				scope.join();
			} catch (StructuredTaskScope.TimeoutException _) {
				// 作用域会在退出 try-with-resources 时取消并等待所有未完成子任务退出；
				// 之后 ST_CLOSED 状态下仍可按序读取已完成子任务的结果与异常。
			}
		}

		List<Outcome<T>> outcomes = new ArrayList<>(subtasks.size());
		for (Subtask<T> subtask : subtasks) {
			outcomes.add(switch (subtask.state()) {
				case SUCCESS -> new Outcome.Succeeded<>(subtask.get());
				case FAILED -> new Outcome.Failed<>(subtask.exception());
				case UNAVAILABLE -> new Outcome.TimedOut<>();
			});
		}
		return List.copyOf(outcomes);
	}

	private static <T> Callable<T> guarded(Callable<T> task, Semaphore concurrencyPermits) {
		if (concurrencyPermits == null) {
			return task;
		}
		return () -> {
			concurrencyPermits.acquire();
			try {
				return task.call();
			} finally {
				concurrencyPermits.release();
			}
		};
	}
}
