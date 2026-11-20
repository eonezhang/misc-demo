package cn.tripcrm.cms.server.column.infrastructure.persistence;

import cn.tripcrm.cms.server.article.infrastructure.persistence.ArticleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ColumnJpaRepository extends JpaRepository<ColumnEntity, Long> {

	Optional<ColumnEntity> findBySiteIdAndId(Long siteId, Long id);

	Optional<ColumnEntity> findBySiteIdAndColumnCode(Long siteId, String columnCode);

	List<ColumnEntity> findAllBySiteIdOrderBySortOrderAscIdAsc(Long siteId);

	/**
	 * 条件更新就是乐观锁的落点：版本不是调用方看到的那一版时影响 0 行，
	 * 由适配器翻译成 409，而不是覆盖别人刚写好的值。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update ColumnEntity item
			   set item.columnCode = :columnCode,
			       item.name = :name,
			       item.sortOrder = :sortOrder,
			       item.enabled = :enabled,
			       item.version = :newVersion,
			       item.updatedBy = :updatedBy,
			       item.updatedAt = :updatedAt
			 where item.siteId = :siteId
			   and item.id = :id
			   and item.version = :expectedVersion
			""")
	int revise(@Param("siteId") Long siteId, @Param("id") Long id,
			@Param("columnCode") String columnCode, @Param("name") String name,
			@Param("sortOrder") int sortOrder, @Param("enabled") boolean enabled,
			@Param("newVersion") long newVersion, @Param("updatedBy") long updatedBy,
			@Param("updatedAt") Instant updatedAt, @Param("expectedVersion") long expectedVersion);

	/**
	 * 删除和"是否还有子栏目"在同一条语句里裁定：并发新增子栏目时 NOT EXISTS 会落败、影响 0 行，
	 * 由适配器翻译成 409，既不会留下孤儿行，也不会把外键冲突漏成 500。
	 */
	@Query("""
			select count(article) > 0
			  from ArticleEntity article
			 where article.siteId = :siteId
			   and article.columnId = :columnId
			""")
	boolean hasArticles(@Param("siteId") Long siteId, @Param("columnId") Long columnId);

	/**
	 * 删除与"是否还有子栏目 / 文章"在同一条语句里裁定：并发新增子栏目或文章时 NOT EXISTS 会落败、
	 * 影响 0 行，由适配器翻译成 409，既不会留下孤儿行，也不会把外键冲突漏成 500。
	 * 软删的文章仍持有栏目外键，因此这里不过滤 deleted_at。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			delete from site_column
			 where site_id = :siteId
			   and id = :id
			   and not exists (
			       select 1
			         from site_column child
			        where child.parent_id = :id
			          and child.site_id = :siteId)
			   and not exists (
			       select 1
			         from article item
			        where item.column_id = :id
			          and item.site_id = :siteId)
			""", nativeQuery = true)
	int deleteIfChildless(@Param("siteId") Long siteId, @Param("id") Long id);
}
