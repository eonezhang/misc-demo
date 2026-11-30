package cn.tripcrm.cms.server.wechat.infrastructure.persistence;

import cn.tripcrm.cms.server.wechat.domain.query.WechatJobPage;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishStatus;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncJobState;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class WechatSyncJobRepositoryAdapter implements WechatSyncJobRepository {

	private static final String COLUMNS = """
			id, site_id, article_id, operation, dedupe_key, state, attempts, lease_expires_at,
			next_attempt_at, retry_of_job_id, remote_media_id, remote_article_id, remote_url,
			imported_article_id, publish_status, confirm_overwrite_remote, error_code, error_message,
			created_by, created_at, started_at, completed_at
			""";

	private final JdbcTemplate jdbc;
	private final RowMapper<WechatSyncJob> mapper = (rs, row) -> new WechatSyncJob(
			rs.getLong("id"),
			rs.getLong("site_id"),
			rs.getLong("article_id"),
			WechatSyncOperation.valueOf(rs.getString("operation")),
			rs.getString("dedupe_key"),
			WechatSyncJobState.valueOf(rs.getString("state")),
			rs.getInt("attempts"),
			instant(rs.getTimestamp("lease_expires_at")),
			instant(rs.getTimestamp("next_attempt_at")),
			nullableLong(rs, "retry_of_job_id"),
			rs.getString("remote_media_id"),
			rs.getString("remote_article_id"),
			rs.getString("remote_url"),
			nullableLong(rs, "imported_article_id"),
			WechatPublishStatus.valueOf(rs.getString("publish_status")),
			rs.getBoolean("confirm_overwrite_remote"),
			rs.getString("error_code"),
			rs.getString("error_message"),
			rs.getLong("created_by"),
			rs.getTimestamp("created_at").toInstant(),
			instant(rs.getTimestamp("started_at")),
			instant(rs.getTimestamp("completed_at")));

	public WechatSyncJobRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public WechatSyncJob create(WechatSyncJob job) {
		return jdbc.query("""
				insert into wechat_sync_job (
					site_id, article_id, operation, dedupe_key, state, attempts, next_attempt_at,
					retry_of_job_id, remote_media_id, remote_article_id, remote_url, imported_article_id,
					publish_status, confirm_overwrite_remote, error_code, error_message, created_by,
					created_at, started_at, completed_at
				) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				returning\n""" + COLUMNS,
				mapper,
				job.siteId(), job.articleId(), job.operation().name(), job.dedupeKey(), job.state().name(),
				job.attempts(), stamp(job.nextAttemptAt()), job.retryOfJobId(), job.remoteMediaId(),
				job.remoteArticleId(), job.remoteUrl(), job.importedArticleId(), job.publishStatus().name(),
				job.confirmOverwriteRemote(), job.errorCode(), job.errorMessage(), job.createdBy(),
				stamp(job.createdAt()), stamp(job.startedAt()), stamp(job.completedAt()))
				.stream().findFirst().orElseThrow();
	}

	@Override
	public Optional<WechatSyncJob> findById(Long siteId, long jobId) {
		return jdbc.query("select " + COLUMNS + " from wechat_sync_job where site_id = ? and id = ?",
				mapper, siteId, jobId).stream().findFirst();
	}

	@Override
	public Optional<WechatSyncJob> findActive(String dedupeKey) {
		return jdbc.query("select " + COLUMNS
						+ " from wechat_sync_job where dedupe_key = ? and state in ('PENDING','RUNNING') "
						+ "order by id desc limit 1",
				mapper, dedupeKey).stream().findFirst();
	}

	@Override
	public Optional<WechatSyncJob> findActiveByArticle(Long siteId, long articleId) {
		return jdbc.query("select " + COLUMNS
						+ " from wechat_sync_job where site_id = ? and article_id = ? "
						+ "and state in ('PENDING','RUNNING') order by id desc limit 1",
				mapper, siteId, articleId).stream().findFirst();
	}

	@Override
	public WechatJobPage findPage(Long siteId, Long articleId, WechatSyncOperation operation,
			WechatSyncJobState state, int page, int size) {
		String predicates = """
				where site_id = ?
				  and (?::bigint is null or article_id = ?::bigint)
				  and (?::varchar is null or operation = ?::varchar)
				  and (?::varchar is null or state = ?::varchar)
				""";
		Object[] args = new Object[] { siteId, articleId, articleId,
				operation == null ? null : operation.name(), operation == null ? null : operation.name(),
				state == null ? null : state.name(), state == null ? null : state.name() };
		long total = jdbc.queryForObject("select count(*) from wechat_sync_job " + predicates,
				Long.class, args);
		List<WechatSyncJob> items = jdbc.query("select " + COLUMNS + " from wechat_sync_job " + predicates
				+ " order by id desc limit ? offset ?", mapper,
				concat(args, size, (long) page * size));
		return new WechatJobPage(items, total, page, size);
	}

	@Override
	public long countSuccessfulPublicationsSince(Long siteId, Instant since) {
		return jdbc.queryForObject("""
				select count(*) from wechat_sync_job
				 where site_id = ? and operation = 'SUBMIT_PUBLICATION'
				   and state = 'SUCCEEDED' and completed_at >= ?
				""", Long.class, siteId, stamp(since));
	}

	@Override
	@Transactional
	public List<WechatSyncJob> claimDue(Instant now, int limit, Duration lease) {
		if (limit <= 0 || lease.isZero() || lease.isNegative()) {
			throw new IllegalArgumentException("claim parameters must be positive");
		}
		Timestamp claimedAt = stamp(now);
		Timestamp leaseExpires = stamp(now.plus(lease));
		return jdbc.query("""
				with claimed as (
					select candidate.id
					  from wechat_sync_job candidate
					 where ((candidate.state = 'PENDING' and candidate.next_attempt_at <= ?)
					    or (candidate.state = 'RUNNING' and candidate.lease_expires_at <= ?))
					 order by candidate.next_attempt_at, candidate.id
					 limit ?
					   for update of candidate skip locked
				)
				update wechat_sync_job target
				   set state = 'RUNNING',
				       attempts = attempts + 1,
				       lease_expires_at = ?,
				       started_at = coalesce(started_at, ?)
				  from claimed
				 where target.id = claimed.id
				returning target.*
				""",
				mapper, claimedAt, claimedAt, limit, leaseExpires, claimedAt);
	}

	@Override
	public void complete(WechatSyncJob job) {
		jdbc.update("""
				update wechat_sync_job
				   set state = ?, lease_expires_at = null, completed_at = ?,
				       remote_media_id = ?, remote_article_id = ?, remote_url = ?,
				       imported_article_id = ?, publish_status = ?, confirm_overwrite_remote = ?,
				       error_code = ?, error_message = ?
				 where id = ? and state = 'RUNNING' and attempts = ?
				""",
				job.state().name(), stamp(job.completedAt()), job.remoteMediaId(), job.remoteArticleId(),
				job.remoteUrl(), job.importedArticleId(), job.publishStatus().name(),
				job.confirmOverwriteRemote(), job.errorCode(), job.errorMessage(), job.id(), job.attempts());
	}

	private static Object[] concat(Object[] source, Object... extra) {
		List<Object> values = new ArrayList<>(List.of(source));
		values.addAll(List.of(extra));
		return values.toArray();
	}

	private static Timestamp stamp(Instant value) {
		return value == null ? null : Timestamp.from(value);
	}

	private static Instant instant(Timestamp value) {
		return value == null ? null : value.toInstant();
	}

	private static Long nullableLong(java.sql.ResultSet rs, String column) throws java.sql.SQLException {
		long value = rs.getLong(column);
		return rs.wasNull() ? null : value;
	}
}
