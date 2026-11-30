package cn.tripcrm.cms.server.wechat.application.job;

import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;

import cn.tripcrm.cms.server.common.concurrent.BoundedFanOut;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;

/** 单实例轮询入口：领取到期任务、有界并发执行；超时/失败的任务保留 lease 由下一轮接管。 */
@Service
public class WechatSyncDispatcher {

	private static final Logger log = LoggerFactory.getLogger(WechatSyncDispatcher.class);
	private static final int WAVE_SIZE = 5;

	private final WechatSyncJobRepository jobs;
	private final WechatJobExecutor executor;
	private final WechatProperties properties;
	private final Clock clock;
	private final AtomicBoolean running = new AtomicBoolean();

	public WechatSyncDispatcher(WechatSyncJobRepository jobs, WechatJobExecutor executor,
			WechatProperties properties, Clock clock) {
		this.jobs = jobs;
		this.executor = executor;
		this.properties = properties;
		this.clock = clock;
	}

	public int dispatchDue() {
		if (!running.compareAndSet(false, true)) {
			return 0;
		}
		try {
			int remaining = properties.jobBatchSize();
			int dispatched = 0;
			while (remaining > 0) {
				List<WechatSyncJob> claims = jobs.claimDue(Instant.now(clock),
						Math.min(remaining, WAVE_SIZE), properties.jobLeaseDuration());
				if (claims.isEmpty()) {
					break;
				}
				dispatchWave(claims);
				dispatched += claims.size();
				remaining -= claims.size();
			}
			return dispatched;
		} finally {
			running.set(false);
		}
	}

	private void dispatchWave(List<WechatSyncJob> claims) {
		List<Callable<Void>> tasks = claims.stream()
				.map(job -> (Callable<Void>) () -> {
					executor.execute(job);
					return null;
				})
				.toList();
		Duration timeout = waveTimeout();
		try {
			List<BoundedFanOut.Outcome<Void>> outcomes = BoundedFanOut.runAll("wechat-sync-wave", tasks, timeout);
			for (int i = 0; i < outcomes.size(); i++) {
				switch (outcomes.get(i)) {
					case BoundedFanOut.Outcome.Succeeded<Void> _ -> {
					}
					case BoundedFanOut.Outcome.Failed<Void> failure ->
							log.warn("WeChat task {} failed; lease remains for takeover",
									claims.get(i).id(), failure.cause());
					case BoundedFanOut.Outcome.TimedOut<Void> _ ->
							log.warn("WeChat task {} timed out; lease remains for takeover", claims.get(i).id());
				}
			}
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("wechat sync dispatch interrupted", interrupted);
		}
	}

	private Duration waveTimeout() {
		long leaseMillis = properties.jobLeaseDuration().toMillis();
		long marginMillis = Math.clamp(leaseMillis / 4, 1L, 2_000L);
		return Duration.ofMillis(Math.max(1L, leaseMillis - marginMillis));
	}
}
