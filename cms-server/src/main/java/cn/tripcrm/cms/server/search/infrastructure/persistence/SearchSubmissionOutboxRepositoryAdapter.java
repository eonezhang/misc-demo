package cn.tripcrm.cms.server.search.infrastructure.persistence;

import cn.tripcrm.cms.server.search.application.SearchSubmissionOutboxPort;
import cn.tripcrm.cms.server.search.domain.SearchChangeType;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionClaim;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionResolution;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionState;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Repository
public class SearchSubmissionOutboxRepositoryAdapter implements SearchSubmissionOutboxPort {

	private final JdbcTemplate jdbc;
	private final RowMapper<SearchSubmissionClaim> claimMapper = (resultSet, rowNumber) ->
			new SearchSubmissionClaim(
					resultSet.getLong("id"),
					new SearchSubmissionIntent(
							resultSet.getLong("site_id"),
							resultSet.getString("site_code"),
							resultSet.getString("source_type"),
							resultSet.getLong("source_id"),
							SearchChangeType.valueOf(resultSet.getString("change_type")),
							resultSet.getString("public_url"),
							resultSet.getLong("source_version"),
							resultSet.getTimestamp("occurred_at").toInstant()),
					resultSet.getString("engine_code"),
					resultSet.getInt("attempts"));

	public SearchSubmissionOutboxRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void append(SearchSubmissionIntent intent, String engineCode) {
		Timestamp occurredAt = Timestamp.from(intent.occurredAt());
		jdbc.update("""
				insert into search_submission_outbox (
					site_id, site_code, source_type, source_id, change_type, public_url,
					source_version, engine_code, state, attempts, next_attempt_at, occurred_at, created_at)
				values (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', 0, ?, ?, ?)
				on conflict (site_id, source_type, source_id, source_version, change_type, engine_code)
				do nothing
				""",
				intent.siteId(), intent.siteCode(), intent.sourceType(), intent.sourceId(),
				intent.changeType().name(), intent.publicUrl(), intent.sourceVersion(), engineCode,
				occurredAt, occurredAt, occurredAt);
	}

	@Override
	@Transactional
	public List<SearchSubmissionClaim> claimDue(Instant now, int limit, Duration leaseDuration) {
		if (limit <= 0) {
			throw new IllegalArgumentException("limit must be positive");
		}
		if (leaseDuration.isZero() || leaseDuration.isNegative()) {
			throw new IllegalArgumentException("leaseDuration must be positive");
		}
		Timestamp claimedAt = Timestamp.from(now);
		Timestamp leaseExpiresAt = Timestamp.from(now.plus(leaseDuration));
		return jdbc.query("""
				with claimed as (
					select candidate.id
					  from search_submission_outbox candidate
					 where ((candidate.state in ('PENDING', 'RETRY') and candidate.next_attempt_at <= ?)
					    or (candidate.state = 'PROCESSING' and candidate.lease_expires_at <= ?))
					   and not exists (
					       select 1
					         from search_submission_outbox predecessor
					        where predecessor.site_id = candidate.site_id
					          and predecessor.source_type = candidate.source_type
					          and predecessor.source_id = candidate.source_id
					          and predecessor.engine_code = candidate.engine_code
					          and predecessor.state not in ('SUCCEEDED', 'FAILED')
					          and (predecessor.source_version < candidate.source_version
					           or (predecessor.source_version = candidate.source_version
					               and predecessor.id < candidate.id))
					   )
					 order by candidate.source_version, candidate.next_attempt_at, candidate.id
					 limit ?
					   for update of candidate skip locked
				)
				update search_submission_outbox target
				   set state = 'PROCESSING',
				       attempts = attempts + 1,
				       lease_expires_at = ?,
				       last_attempt_at = ?
				  from claimed
				 where target.id = claimed.id
				returning target.id, target.site_id, target.site_code, target.source_type,
				          target.source_id, target.change_type, target.public_url,
				          target.source_version, target.occurred_at, target.engine_code,
				          target.attempts
				""",
				claimMapper,
				claimedAt, claimedAt, limit, leaseExpiresAt, claimedAt);
	}

	@Override
	@Transactional
	public void complete(SearchSubmissionClaim claim, SubmissionResult result,
			SearchSubmissionResolution resolution, Instant completedAt) {
		boolean terminal = resolution.state() == SearchSubmissionState.SUCCEEDED
				|| resolution.state() == SearchSubmissionState.FAILED;
		jdbc.update("""
				update search_submission_outbox
				   set state = ?,
				       next_attempt_at = coalesce(?, next_attempt_at),
				       lease_expires_at = null,
				       http_status = ?,
				       last_result_code = ?,
				       last_message = ?,
				       completed_at = ?
				 where id = ?
				   and state = 'PROCESSING'
				   and attempts = ?
				""",
				resolution.state().name(),
				resolution.nextAttemptAt() == null ? null : Timestamp.from(resolution.nextAttemptAt()),
				result.httpStatus(), result.code(), result.message(),
				terminal ? Timestamp.from(completedAt) : null, claim.id(), claim.attempt());
	}
}
