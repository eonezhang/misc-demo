package cn.tripcrm.cms.server.infrastructure.persistence.article;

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

	/** 只保留最新的一份历史快照；更旧的在上线新版本时清掉（不做全量版本列表）。 */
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
}
