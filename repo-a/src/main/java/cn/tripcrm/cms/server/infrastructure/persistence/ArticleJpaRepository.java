package cn.tripcrm.cms.server.infrastructure.persistence;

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

	/** 审核类动作只推进文章版本与最后修改人，不改 slug、栏目与线上状态。 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update ArticleEntity item
			   set item.version = :newVersion,
			       item.updatedBy = :updatedBy,
			       item.updatedAt = :updatedAt
			 where item.siteId = :siteId
			   and item.id = :id
			   and item.version = :expectedVersion
			   and item.deletedAt is null
			""")
	int advanceVersion(@Param("siteId") Long siteId, @Param("id") Long id, @Param("newVersion") long newVersion,
			@Param("updatedBy") long updatedBy, @Param("updatedAt") Instant updatedAt,
			@Param("expectedVersion") long expectedVersion);
}
