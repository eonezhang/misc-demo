package cn.tripcrm.cms.server.article.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PublishedVersionJpaRepository extends JpaRepository<PublishedVersionEntity, Long> {

	Optional<PublishedVersionEntity> findBySiteIdAndArticleIdAndSupersededAtIsNull(Long siteId, Long articleId);

	/** 新版本上线时，原当前版本降为历史快照。 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update PublishedVersionEntity item
			   set item.supersededAt = :supersededAt
			 where item.articleId = :articleId
			   and item.supersededAt is null
			""")
	int supersede(@Param("articleId") Long articleId, @Param("supersededAt") Instant supersededAt);

	/**
	 * 只保留最新的一份历史快照；更旧的在上线新版本时清掉（不做全量版本列表）。
	 * 删父行前必须先由 pruneHistoryTags 清掉 published_version_tag 的子行：
	 * 外键 fk_published_version_tag_version 为 NO ACTION。两者的 keep 判据必须逐字一致。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			delete from published_version
			 where article_id = :articleId
			   and superseded_at is not null
			   and id <> (select keep.id
			                from published_version keep
			               where keep.article_id = :articleId
			                 and keep.superseded_at is not null
			               order by keep.published_at desc, keep.id desc
			               limit 1)
			""", nativeQuery = true)
	int pruneHistory(@Param("articleId") Long articleId);

	/**
	 * 与 pruneHistory 的「保留最新历史快照」判据逐字一致：删父版本前，先清掉
	 * 这些版本在 published_version_tag（V15 遗留镜像表）里的子行。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			delete from published_version_tag
			 where published_version_id in (
			     select pv.id
			       from published_version pv
			      where pv.article_id = :articleId
			        and pv.superseded_at is not null
			        and pv.id <> (select keep.id
			                        from published_version keep
			                       where keep.article_id = :articleId
			                         and keep.superseded_at is not null
			                       order by keep.published_at desc, keep.id desc
			                       limit 1))
			""", nativeQuery = true)
	int pruneHistoryTags(@Param("articleId") Long articleId);
}
