package cn.tripcrm.cms.server.search.application;

import cn.tripcrm.cms.server.common.concurrent.BoundedFanOut;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionClaim;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionResolution;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionRetryPolicy;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class SearchSubmissionDispatcher {

	private static final Logger log = LoggerFactory.getLogger(SearchSubmissionDispatcher.class);

	private final SearchSubmissionOutboxPort outbox;
	private final SearchEngineRegistry engines;
	private final SearchEngineProfilePort profiles;
	private final SearchSubmissionRetryPolicy retryPolicy;
	private final SearchSubmissionProperties properties;
	private final Clock clock;
	private final AtomicBoolean running = new AtomicBoolean();

	public SearchSubmissionDispatcher(SearchSubmissionOutboxPort outbox, SearchEngineRegistry engines,
			SearchEngineProfilePort profiles, SearchSubmissionRetryPolicy retryPolicy,
			SearchSubmissionProperties properties, Clock clock) {
		this.outbox = outbox;
		this.engines = engines;
		this.profiles = profiles;
		this.retryPolicy = retryPolicy;
		this.properties = properties;
		this.clock = clock;
	}

	public int dispatchDue() {
		if (!running.compareAndSet(false, true)) {
			return 0;
		}
		try {
			int remaining = properties.batchSize();
			int dispatched = 0;
			while (remaining > 0) {
				int waveSize = Math.min(remaining, properties.maxConcurrentRequests());
				List<SearchSubmissionClaim> claims = outbox.claimDue(Instant.now(clock), waveSize,
						properties.leaseDuration());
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

	private void dispatchWave(List<SearchSubmissionClaim> claims) {
		List<Callable<Void>> tasks = claims.stream()
				.map(claim -> (Callable<Void>) () -> {
					dispatchOne(claim);
					return null;
				})
				.toList();
		Duration waveTimeout = waveTimeout();
		List<BoundedFanOut.Outcome<Void>> outcomes;
		try {
			outcomes = BoundedFanOut.runAll("search-submission-wave", tasks, waveTimeout);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("search submission dispatch interrupted", interrupted);
		}
		for (int i = 0; i < outcomes.size(); i++) {
			switch (outcomes.get(i)) {
				case BoundedFanOut.Outcome.Succeeded<Void> _ -> {
				}
				case BoundedFanOut.Outcome.Failed<Void>(var cause) ->
						log.warn("Search submission completion failed for outboxId={}; claim remains leased for takeover",
								claims.get(i).id(), cause);
				case BoundedFanOut.Outcome.TimedOut<Void> _ ->
						log.warn("Search submission timed out after {}ms for outboxId={}; claim remains leased for takeover",
								waveTimeout.toMillis(), claims.get(i).id());
			}
		}
	}

	private Duration waveTimeout() {
		long leaseMillis = properties.leaseDuration().toMillis();
		long marginMillis = Math.clamp(leaseMillis / 4, 1L, 2_000L);
		return Duration.ofMillis(Math.max(1L, leaseMillis - marginMillis));
	}

	private void dispatchOne(SearchSubmissionClaim claim) {
		SubmissionResult result = submit(claim);
		if (Thread.currentThread().isInterrupted()) {
			return;
		}
		Instant completedAt = Instant.now(clock);
		SearchSubmissionResolution resolution = retryPolicy.resolve(claim, result, completedAt);
		outbox.complete(claim, result, resolution, completedAt);
	}

	private SubmissionResult submit(SearchSubmissionClaim claim) {
		Optional<SearchEngineAdapter> adapter = engines.find(claim.engineCode());
		if (adapter.isEmpty()) {
			return SubmissionResult.rejected(null, "ENGINE_NOT_REGISTERED", null);
		}
		Optional<SearchEngineContext> context = profiles.findEnabled(
				claim.engineCode(), claim.intent().siteCode());
		if (context.isEmpty()) {
			return SubmissionResult.rejected(null, "ENGINE_NOT_ENABLED", null);
		}
		if (!adapter.get().supports(claim.intent().changeType())) {
			return SubmissionResult.rejected(null, "CHANGE_NOT_SUPPORTED", null);
		}
		try {
			SubmissionResult result = adapter.get().submit(claim.intent(), context.get());
			return result == null
					? SubmissionResult.retryable(null, "EMPTY_ADAPTER_RESULT", null)
					: result;
		} catch (RuntimeException failure) {
			log.warn("Search engine adapter failed for engine={} outboxId={}", claim.engineCode(), claim.id());
			return SubmissionResult.retryable(null, "ADAPTER_FAILURE", null);
		}
	}
}
