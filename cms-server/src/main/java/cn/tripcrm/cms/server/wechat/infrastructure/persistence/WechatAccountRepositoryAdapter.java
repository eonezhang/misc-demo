package cn.tripcrm.cms.server.wechat.infrastructure.persistence;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatAccountRepository;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Optional;

/** JDBC 适配器：只负责 SQL 与行映射，版本规则由领域对象判定。 */
@Repository
public class WechatAccountRepositoryAdapter implements WechatAccountRepository {

	private static final String COLUMNS = """
			site_id, enabled, default_author, comment_enabled, only_fans_can_comment,
			version, updated_by, last_verified_at, last_verification_error, created_at, updated_at
			""";

	private final JdbcTemplate jdbc;
	private final RowMapper<WechatAccount> mapper = (rs, row) -> new WechatAccount(
			rs.getLong("site_id"),
			rs.getBoolean("enabled"),
			rs.getString("default_author"),
			rs.getBoolean("comment_enabled"),
			rs.getBoolean("only_fans_can_comment"),
			rs.getLong("version"),
			rs.getLong("updated_by"),
			timestamp(rs, "last_verified_at"),
			rs.getString("last_verification_error"),
			rs.getTimestamp("created_at").toInstant(),
			rs.getTimestamp("updated_at").toInstant());

	public WechatAccountRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Optional<WechatAccount> findBySiteId(Long siteId) {
		return jdbc.query("select " + COLUMNS + " from wechat_account where site_id = ?", mapper, siteId)
				.stream().findFirst();
	}

	@Override
	public WechatAccount create(WechatAccount account) {
		jdbc.update("""
				insert into wechat_account (""" + COLUMNS + """
				) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				on conflict (site_id) do nothing
				""",
				account.siteId(), account.enabled(), account.defaultAuthor(), account.commentEnabled(),
				account.onlyFansCanComment(), account.version(), account.updatedBy(),
				stamp(account.lastVerifiedAt()), account.lastVerificationErrorCode(),
				stamp(account.createdAt()), stamp(account.updatedAt()));
		return findBySiteId(account.siteId()).orElseThrow();
	}

	@Override
	@Transactional
	public WechatAccount update(WechatAccount account, long expectedVersion) {
		int updated = jdbc.update("""
				update wechat_account
				   set enabled = ?, default_author = ?, comment_enabled = ?, only_fans_can_comment = ?,
				       version = ?, updated_by = ?, updated_at = ?
				 where site_id = ? and version = ?
				""",
				account.enabled(), account.defaultAuthor(), account.commentEnabled(),
				account.onlyFansCanComment(), account.version(), account.updatedBy(),
				stamp(account.updatedAt()), account.siteId(), expectedVersion);
		if (updated == 1) {
			return account;
		}
		WechatAccount current = findBySiteId(account.siteId()).orElseThrow();
		throw new BusinessException(WechatErrorCode.WECHAT_SETTINGS_VERSION_CONFLICT,
				current.version(), current.updatedBy());
	}

	@Override
	public WechatAccount updateVerification(WechatAccount account) {
		jdbc.update("""
				update wechat_account
				   set last_verified_at = ?, last_verification_error = ?
				 where site_id = ?
				""", stamp(account.lastVerifiedAt()), account.lastVerificationErrorCode(), account.siteId());
		return account;
	}

	private static java.sql.Timestamp stamp(java.time.Instant value) {
		return value == null ? null : Timestamp.from(value);
	}

	private static java.time.Instant timestamp(java.sql.ResultSet rs, String column) throws java.sql.SQLException {
		Timestamp value = rs.getTimestamp(column);
		return value == null ? null : value.toInstant();
	}
}
