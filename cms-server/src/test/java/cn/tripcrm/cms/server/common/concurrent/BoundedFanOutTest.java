package cn.tripcrm.cms.server.common.concurrent;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoundedFanOutTest {

	@Test
	void runsOnNamedVirtualThreadsAndIsolatesFailures() throws Exception {
		List<Callable<String>> tasks = List.of(
				() -> {
					assertThat(Thread.currentThread().isVirtual()).isTrue();
					assertThat(Thread.currentThread().getName()).startsWith("test-fanout-");
					return "ok-1";
				},
				() -> {
					throw new IllegalStateException("boom");
				},
				() -> "ok-3");

		List<BoundedFanOut.Outcome<String>> outcomes = BoundedFanOut.runAll(
				"test-fanout", tasks, Duration.ofSeconds(2));

		assertThat(outcomes).hasSize(3);
		assertThat(outcomes.get(0)).isEqualTo(new BoundedFanOut.Outcome.Succeeded<>("ok-1"));
		assertThat(outcomes.get(1)).isInstanceOfSatisfying(BoundedFanOut.Outcome.Failed.class,
				failed -> assertThat(failed.cause())
						.isInstanceOf(IllegalStateException.class)
						.hasMessage("boom"));
		assertThat(outcomes.get(2)).isEqualTo(new BoundedFanOut.Outcome.Succeeded<>("ok-3"));
	}

	@Test
	void cancelsSlowSubtasksOnTimeoutWhileKeepingFastResults() throws Exception {
		CountDownLatch slowInterrupted = new CountDownLatch(1);
		List<Callable<String>> tasks = List.of(
				() -> "fast",
				() -> {
					try {
						Thread.sleep(Duration.ofSeconds(10));
						return "late";
					} catch (InterruptedException interrupted) {
						slowInterrupted.countDown();
						throw interrupted;
					}
				});

		List<BoundedFanOut.Outcome<String>> outcomes = BoundedFanOut.runAll(
				"timeout-fanout", tasks, Duration.ofMillis(120));

		assertThat(outcomes.get(0)).isEqualTo(new BoundedFanOut.Outcome.Succeeded<>("fast"));
		assertThat(outcomes.get(1)).isEqualTo(new BoundedFanOut.Outcome.TimedOut<>());
		assertThat(slowInterrupted.await(2, TimeUnit.SECONDS)).isTrue();
	}

	@Test
	void enforcesConcurrencyPermitsAndNeverLeaksPermitsAcrossFailuresAndTimeouts() throws Exception {
		Semaphore permits = new Semaphore(2);
		AtomicInteger active = new AtomicInteger();
		AtomicInteger maxObserved = new AtomicInteger();
		List<Callable<String>> tasks = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			final int index = i;
			tasks.add(() -> {
				int now = active.incrementAndGet();
				maxObserved.accumulateAndGet(now, Math::max);
				try {
					if (index == 1) {
						throw new IllegalArgumentException("fail");
					}
					if (index == 5) {
						Thread.sleep(Duration.ofSeconds(5));
					} else {
						Thread.sleep(Duration.ofMillis(40));
					}
					return "done-" + index;
				} finally {
					active.decrementAndGet();
				}
			});
		}

		List<BoundedFanOut.Outcome<String>> outcomes = BoundedFanOut.runAll(
				"bounded-fanout", tasks, Duration.ofMillis(200), permits);

		assertThat(maxObserved.get()).isLessThanOrEqualTo(2);
		assertThat(permits.availablePermits()).isEqualTo(2);
		assertThat(outcomes).hasSize(6);
		assertThat(outcomes.get(1)).isInstanceOf(BoundedFanOut.Outcome.Failed.class);
		assertThat(outcomes.get(5)).isEqualTo(new BoundedFanOut.Outcome.TimedOut<>());
	}

	@Test
	void ownerInterruptionCancelsChildrenAndRestoresOrThrowsInterruptedException() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch childInterrupted = new CountDownLatch(1);
		AtomicBoolean threwInterrupted = new AtomicBoolean();
		Thread owner = Thread.currentThread();

		Thread interrupter = Thread.ofVirtual().start(() -> {
			try {
				if (started.await(2, TimeUnit.SECONDS)) {
					owner.interrupt();
				}
			} catch (InterruptedException ignored) {
				Thread.currentThread().interrupt();
			}
		});

		try {
			assertThatThrownBy(() -> BoundedFanOut.runAll("interrupt-fanout", List.of(() -> {
				started.countDown();
				try {
					Thread.sleep(Duration.ofSeconds(10));
					return "never";
				} catch (InterruptedException interrupted) {
					childInterrupted.countDown();
					throw interrupted;
				}
			}), Duration.ofSeconds(10))).isInstanceOf(InterruptedException.class);
			threwInterrupted.set(true);
		} finally {
			Thread.interrupted();
			interrupter.join(2_000);
		}

		assertThat(threwInterrupted.get()).isTrue();
		assertThat(childInterrupted.await(2, TimeUnit.SECONDS)).isTrue();
	}
}
