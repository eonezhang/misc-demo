package cn.tripcrm.cms.server.search.infrastructure.persistence;

import cn.tripcrm.cms.server.search.application.SearchSubmissionOutboxPort;
import cn.tripcrm.cms.server.search.domain.SearchChangeType;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionClaim;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionResolution;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SearchSubmissionOutboxPersistenceTest extends HttpApiSeamTest {

	@Autowired
	private SearchSubmissionOutboxPort outbox;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Test
	void duplicateAppendIsIdempotentAndAClaimCanBeCompletedOnce() {
		Long siteId = jdbc.queryForObject("""
				insert into site (site_code, name, enabled, created_at)
				values ('outbox-site', 'Outbox Site', true, now())
				returning id
				""", Long.class);
		Instant occurredAt = Instant.parse("2026-11-26T12:00:00Z");
		SearchSubmissionIntent intent = new SearchSubmissionIntent(siteId, "outbox-site", "ARTICLE", 31L,
				SearchChangeType.UPSERT, "https://outbox.example.test/articles/persisted", 5L, occurredAt);
		SearchSubmissionIntent newerIntent = new SearchSubmissionIntent(siteId, "outbox-site", "ARTICLE", 31L,
				SearchChangeType.REMOVE, "https://outbox.example.test/articles/persisted", 6L,
				occurredAt.plusSeconds(1));
		TransactionTemplate transaction = new TransactionTemplate(transactionManager);
		transaction.executeWithoutResult(status -> {
			outbox.append(intent, "indexnow");
			outbox.append(intent, "indexnow");
			outbox.append(newerIntent, "indexnow");
		});

		assertThat(jdbc.queryForObject("select count(*) from search_submission_outbox", Integer.class))
				.isEqualTo(2);
		List<SearchSubmissionClaim> claims = outbox.claimDue(occurredAt.plusSeconds(1), 10,
				Duration.ofSeconds(30));
		assertThat(claims).singleElement().satisfies(claim -> {
			assertThat(claim.engineCode()).isEqualTo("indexnow");
			assertThat(claim.attempt()).isEqualTo(1);
			assertThat(claim.intent()).isEqualTo(intent);
		});

		outbox.complete(claims.getFirst(), SubmissionResult.accepted(202, "INDEXNOW_ACCEPTED"),
				SearchSubmissionResolution.accepted(), occurredAt.plusSeconds(1));

		List<SearchSubmissionClaim> newerClaims = outbox.claimDue(occurredAt.plusSeconds(1), 10,
				Duration.ofSeconds(30));
		assertThat(newerClaims).singleElement().satisfies(claim -> {
			assertThat(claim.intent()).isEqualTo(newerIntent);
			assertThat(claim.attempt()).isEqualTo(1);
		});
		outbox.complete(newerClaims.getFirst(), SubmissionResult.accepted(202, "INDEXNOW_ACCEPTED"),
				SearchSubmissionResolution.accepted(), occurredAt.plusSeconds(2));

		List<Map<String, Object>> rows = jdbc.queryForList(
				"select state, attempts, completed_at, http_status from search_submission_outbox order by source_version");
		assertThat(rows).allSatisfy(row -> {
			assertThat(row)
					.containsEntry("state", "SUCCEEDED")
					.containsEntry("attempts", 1)
					.containsEntry("http_status", 202);
			assertThat(row.get("completed_at")).isNotNull();
		});
		assertThat(outbox.claimDue(occurredAt.plusSeconds(100), 10, Duration.ofSeconds(30))).isEmpty();
	}
}
