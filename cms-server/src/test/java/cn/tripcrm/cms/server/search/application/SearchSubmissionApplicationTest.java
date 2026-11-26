package cn.tripcrm.cms.server.search.application;

import cn.tripcrm.cms.server.search.domain.SearchChangeType;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionClaim;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionResolution;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionState;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchSubmissionApplicationTest {

	private static final Instant NOW = Instant.parse("2026-11-26T12:00:00Z");

	@Test
	void recorderFansOutToEveryEnabledSupportingEngine() {
		SearchEngineAdapter alpha = adapter("alpha", SubmissionResult.accepted(200, "OK"));
		SearchEngineAdapter beta = adapter("beta", SubmissionResult.accepted(202, "OK"));
		SearchEngineAdapter disabled = adapter("disabled", SubmissionResult.accepted(200, "OK"));
		CapturingOutbox outbox = new CapturingOutbox();
		SearchEngineRegistry registry = new SearchEngineRegistry(List.of(alpha, beta, disabled));
		SearchEngineProfilePort profiles = (engineCode, siteCode) -> Set.of("alpha", "beta").contains(engineCode)
				? Optional.of(new SearchEngineContext(engineCode, siteCode, Map.of()))
				: Optional.empty();

		new SearchSubmissionRecorder(registry, profiles, outbox).record(intent());

		assertThat(outbox.appendedEngines).containsExactlyInAnyOrder("alpha", "beta");
		assertThat(outbox.appendedIntents)
				.allSatisfy(recorded -> assertThat(recorded).isEqualTo(intent()));
	}

	@Test
	void registryRejectsTwoAdaptersWithTheSameCode() {
		assertThatThrownBy(() -> new SearchEngineRegistry(List.of(
				adapter("duplicate", SubmissionResult.accepted(200, "OK")),
				adapter("duplicate", SubmissionResult.accepted(200, "OK")))))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("duplicate search engine adapter");
	}

	@Test
	void dispatcherSubmitsToAllClaimedEnginesAndKeepsResultsIndependent() {
		SearchSubmissionClaim acceptedClaim = new SearchSubmissionClaim(1, intent(), "alpha", 1);
		SearchSubmissionClaim rejectedClaim = new SearchSubmissionClaim(2, intent(), "beta", 1);
		CapturingOutbox outbox = new CapturingOutbox(List.of(acceptedClaim, rejectedClaim));
		SearchEngineRegistry registry = new SearchEngineRegistry(List.of(
				adapter("alpha", SubmissionResult.accepted(200, "OK")),
				adapter("beta", SubmissionResult.rejected(403, "FORBIDDEN", null))));
		SearchEngineProfilePort profiles = (engineCode, siteCode) -> Optional.of(
				new SearchEngineContext(engineCode, siteCode, Map.of()));
		SearchSubmissionProperties properties = properties(2, 2, 4, Duration.ofSeconds(2), Duration.ofMinutes(1));
		SearchSubmissionDispatcher dispatcher = new SearchSubmissionDispatcher(
				outbox, registry, profiles, new SearchSubmissionRetryPolicy(properties), properties,
				Clock.fixed(NOW, ZoneOffset.UTC));

		assertThat(dispatcher.dispatchDue()).isEqualTo(2);
		assertThat(outbox.completed.get(1L).resolution().state()).isEqualTo(SearchSubmissionState.SUCCEEDED);
		assertThat(outbox.completed.get(2L).resolution().state()).isEqualTo(SearchSubmissionState.FAILED);
		assertThat(outbox.completed.get(2L).result().httpStatus()).isEqualTo(403);
	}

	@Test
	void retryPolicyUsesBoundedExponentialBackoffAndTerminates() {
		SearchSubmissionProperties properties = properties(20, 4, 3,
				Duration.ofSeconds(2), Duration.ofSeconds(5));
		SearchSubmissionRetryPolicy policy = new SearchSubmissionRetryPolicy(properties);
		SubmissionResult retryable = SubmissionResult.retryable(503, "HTTP_503", null);
		SearchSubmissionClaim firstAttempt = new SearchSubmissionClaim(1, intent(), "alpha", 1);
		SearchSubmissionClaim secondAttempt = new SearchSubmissionClaim(1, intent(), "alpha", 2);
		SearchSubmissionClaim lastAttempt = new SearchSubmissionClaim(1, intent(), "alpha", 3);

		assertThat(policy.resolve(firstAttempt, retryable, NOW).nextAttemptAt())
				.isEqualTo(NOW.plusSeconds(2));
		assertThat(policy.resolve(secondAttempt, retryable, NOW).nextAttemptAt())
				.isEqualTo(NOW.plusSeconds(4));
		assertThat(policy.resolve(lastAttempt, retryable, NOW).state())
				.isEqualTo(SearchSubmissionState.FAILED);
	}

	private static SearchEngineAdapter adapter(String code, SubmissionResult result) {
		return new SearchEngineAdapter() {
			@Override
			public String engineCode() {
				return code;
			}

			@Override
			public SubmissionResult submit(SearchSubmissionIntent intent, SearchEngineContext context) {
				return result;
			}
		};
	}

	private static SearchSubmissionIntent intent() {
		return new SearchSubmissionIntent(11L, "news", "ARTICLE", 7L,
				SearchChangeType.UPSERT, "https://news.example.test/articles/search-design", 3L, NOW);
	}

	private static SearchSubmissionProperties properties(int batchSize, int concurrent, int attempts,
			Duration initialRetryDelay, Duration maximumRetryDelay) {
		return new SearchSubmissionProperties(false, 1000, batchSize, concurrent, attempts,
				Duration.ofSeconds(30), Duration.ofSeconds(10), initialRetryDelay, maximumRetryDelay, Map.of());
	}

	private static final class CapturingOutbox implements SearchSubmissionOutboxPort {

		private final List<String> appendedEngines = new ArrayList<>();
		private final List<SearchSubmissionIntent> appendedIntents = new ArrayList<>();
		private final List<SearchSubmissionClaim> claims;
		private final AtomicBoolean claimed = new AtomicBoolean();
		private final Map<Long, Completion> completed = new ConcurrentHashMap<>();

		private CapturingOutbox() {
			this(List.of());
		}

		private CapturingOutbox(List<SearchSubmissionClaim> claims) {
			this.claims = claims;
		}

		@Override
		public synchronized void append(SearchSubmissionIntent intent, String engineCode) {
			appendedIntents.add(intent);
			appendedEngines.add(engineCode);
		}

		@Override
		public List<SearchSubmissionClaim> claimDue(Instant now, int limit, Duration leaseDuration) {
			return claimed.compareAndSet(false, true) ? claims : List.of();
		}

		@Override
		public void complete(SearchSubmissionClaim claim, SubmissionResult result,
				SearchSubmissionResolution resolution, Instant completedAt) {
			completed.put(claim.id(), new Completion(result, resolution));
		}
	}

	private record Completion(SubmissionResult result, SearchSubmissionResolution resolution) {
	}
}
