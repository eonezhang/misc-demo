package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.value.DueScheduledPublication;
import cn.tripcrm.cms.server.article.domain.repository.ScheduledPublicationRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * 到期预约的原子领取：FOR UPDATE SKIP LOCKED 让并发轮询只处理一次（ADR-0006）。
 * 同时锁住 article_revision 与 article 两行，避免与后台的撤回/编辑在加锁顺序上打结。
 */
@Repository
public class ScheduledPublicationRepositoryAdapter implements ScheduledPublicationRepository {

	private final JdbcTemplate jdbc;

	public ScheduledPublicationRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<DueScheduledPublication> claimDue(Instant now) {
		return jdbc.query("""
				select revision.site_id, revision.article_id
				  from article_revision revision
				  join article article
				    on article.id = revision.article_id
				   and article.site_id = revision.site_id
				 where revision.publish_at is not null
				   and revision.publish_at <= ?
				   and article.deleted_at is null
				 order by revision.publish_at asc, revision.id asc
				 limit 100
				   for update of revision, article skip locked
				""",
				(rs, row) -> new DueScheduledPublication(rs.getLong("site_id"), rs.getLong("article_id")),
				Timestamp.from(now));
	}
}
