package cn.tripcrm.cms.server.article.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ArticleJpaRepository extends JpaRepository<ArticleEntity, Long> {

	Optional<ArticleEntity> findBySiteIdAndIdAndDeletedAtIsNull(Long siteId, Long id);

	/** 前台按 slug 定位已上线文章；线上事实由调用方再判断一次。 */
	Optional<ArticleEntity> findBySiteIdAndSlugAndDeletedAtIsNull(Long siteId, String slug);

	List<ArticleEntity> findBySiteIdAndIdInAndDeletedAtIsNull(Long siteId, Collection<Long> ids);

	/**
	 * 条件更新就是乐观锁的落点：版本不是调用方看到的那一版时影响 0 行，
	 * 由适配器翻译成 409，而不是覆盖别人刚写好的版本。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update ArticleEntity item
			   set item.slug = :slug,
			       item.columnId = :columnId,
			       item.version = :newVersion,
			       item.updatedBy = :updatedBy,
			       item.updatedAt = :updatedAt
			 where item.siteId = :siteId
			   and item.id = :id
			   and item.version = :expectedVersion
			   and item.deletedAt is null
			""")
	int revise(@Param("siteId") Long siteId, @Param("id") Long id, @Param("slug") String slug,
			@Param("columnId") Long columnId, @Param("newVersion") long newVersion,
			@Param("updatedBy") long updatedBy, @Param("updatedAt") Instant updatedAt,
			@Param("expectedVersion") long expectedVersion);

	/**
	 * 审核、发布与撤回共用的一次条件更新：版本、最后修改人、线上状态与发布时间一起推进。
	 * 线上状态由领域对象给出，因此提交与打回写入的仍是原值，发布与撤回才会真正改变它。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update ArticleEntity item
			   set item.publicationState = :publicationState,
			       item.publishedAt = :publishedAt,
			       item.version = :newVersion,
			       item.updatedBy = :updatedBy,
			       item.updatedAt = :updatedAt
			 where item.siteId = :siteId
			   and item.id = :id
			   and item.version = :expectedVersion
			   and item.deletedAt is null
			""")
	int transition(@Param("siteId") Long siteId, @Param("id") Long id,
			@Param("publicationState") String publicationState, @Param("publishedAt") Instant publishedAt,
			@Param("newVersion") long newVersion, @Param("updatedBy") long updatedBy,
			@Param("updatedAt") Instant updatedAt, @Param("expectedVersion") long expectedVersion);

	/** 软删终态：只写 deleted_at 与版本，不碰线上状态与内容。 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update ArticleEntity item
			   set item.deletedAt = :deletedAt,
			       item.version = :newVersion,
			       item.updatedBy = :updatedBy,
			       item.updatedAt = :updatedAt
			 where item.siteId = :siteId
			   and item.id = :id
			   and item.version = :expectedVersion
			   and item.deletedAt is null
			""")
	int softDelete(@Param("siteId") Long siteId, @Param("id") Long id, @Param("deletedAt") Instant deletedAt,
			@Param("newVersion") long newVersion, @Param("updatedBy") long updatedBy,
			@Param("updatedAt") Instant updatedAt, @Param("expectedVersion") long expectedVersion);

	/** 纯计数器：数据库内的原子自增，不参与乐观锁，也不经任何缓存链路。 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			update article
			   set view_count = view_count + 1
			 where site_id = :siteId
			   and id = :id
			   and deleted_at is null
			""", nativeQuery = true)
	int incrementViewCount(@Param("siteId") Long siteId, @Param("id") Long id);
}
