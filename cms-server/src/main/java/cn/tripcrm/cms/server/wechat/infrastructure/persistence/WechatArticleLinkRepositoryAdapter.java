package cn.tripcrm.cms.server.wechat.infrastructure.persistence;

import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatArticleLinkRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class WechatArticleLinkRepositoryAdapter implements WechatArticleLinkRepository {

	private static final String COLUMNS = """
			id, site_id, article_id, synced_version, remote_media_id, remote_article_id, remote_url,
			remote_updated_at, publish_status, publish_id, publish_checked_at, last_synced_at,
			last_error_code, content_hash, created_at, updated_at
			""";

	private final JdbcTemplate jdbc;
	private final RowMapper<WechatArticleLink> mapper = (rs, row) -> new WechatArticleLink(
			rs.getLong("id"),
			rs.getLong("site_id"),
			rs.getLong("article_id"),
			rs.getLong("synced_version"),
			rs.getString("remote_media_id"),
			rs.getString("remote_article_id"),
			rs.getString("remote_url"),
			instant(rs.getTimestamp("remote_updated_at")),
			WechatPublishStatus.valueOf(rs.getString("publish_status")),
			rs.getString("publish_id"),
			instant(rs.getTimestamp("publish_checked_at")),
			instant(rs.getTimestamp("last_synced_at")),
			rs.getString("last_error_code"),
			rs.getString("content_hash"),
			rs.getTimestamp("created_at").toInstant(),
			rs.getTimestamp("updated_at").toInstant());

	public WechatArticleLinkRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Optional<WechatArticleLink> findByArticle(Long siteId, long articleId) {
		return jdbc.query("select " + COLUMNS + " from wechat_article_link "
						+ "where site_id = ? and article_id = ?", mapper, siteId, articleId)
				.stream().findFirst();
	}

	@Override
	public List<WechatArticleLink> findPublishing(int limit) {
		if (limit <= 0) {
			return List.of();
		}
		return jdbc.query("select " + COLUMNS + " from wechat_article_link "
						+ "where publish_status = 'PUBLISHING' and publish_id is not null "
						+ "order by publish_checked_at nulls first, id limit ?",
				mapper, limit);
	}

	@Override
	public WechatArticleLink save(WechatArticleLink link) {
		return jdbc.query("""
				insert into wechat_article_link (
					site_id, article_id, synced_version, remote_media_id, remote_article_id, remote_url,
					remote_updated_at, publish_status, publish_id, publish_checked_at, last_synced_at,
					last_error_code, content_hash, created_at, updated_at
				) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				on conflict (site_id, article_id) do update set
					synced_version = excluded.synced_version,
					remote_media_id = excluded.remote_media_id,
					remote_article_id = excluded.remote_article_id,
					remote_url = excluded.remote_url,
					remote_updated_at = excluded.remote_updated_at,
					publish_status = excluded.publish_status,
					publish_id = excluded.publish_id,
					publish_checked_at = excluded.publish_checked_at,
					last_synced_at = excluded.last_synced_at,
					last_error_code = excluded.last_error_code,
					content_hash = excluded.content_hash,
					updated_at = excluded.updated_at
				returning
				""" + COLUMNS,
				mapper,
				link.siteId(), link.articleId(), link.syncedVersion(), link.remoteMediaId(),
				link.remoteArticleId(), link.remoteUrl(), stamp(link.remoteUpdatedAt()),
				link.publishStatus().name(), link.publishId(), stamp(link.publishCheckedAt()),
				stamp(link.lastSyncedAt()), link.lastErrorCode(), link.contentHash(),
				stamp(link.createdAt()), stamp(link.updatedAt()))
				.stream().findFirst().orElseThrow();
	}

	@Override
	public void savePublicationCheck(WechatArticleLink link) {
		jdbc.update("""
				update wechat_article_link
				   set publish_status = ?,
				       remote_article_id = coalesce(?, remote_article_id),
				       remote_url = coalesce(?, remote_url),
				       publish_checked_at = ?,
				       updated_at = ?
				 where id = ? and publish_id = ? and publish_status = 'PUBLISHING'
				""",
				link.publishStatus().name(), link.remoteArticleId(), link.remoteUrl(),
				stamp(link.publishCheckedAt()), stamp(link.updatedAt()), link.id(), link.publishId());
	}

	private static Timestamp stamp(Instant value) {
		return value == null ? null : Timestamp.from(value);
	}

	private static Instant instant(Timestamp value) {
		return value == null ? null : value.toInstant();
	}
}
