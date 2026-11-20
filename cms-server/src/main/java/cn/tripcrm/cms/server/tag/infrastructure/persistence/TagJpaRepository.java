package cn.tripcrm.cms.server.tag.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TagJpaRepository extends JpaRepository<TagEntity, Long> {

	Optional<TagEntity> findBySiteIdAndId(Long siteId, Long id);

	Optional<TagEntity> findBySiteIdAndNormalizedName(Long siteId, String normalizedName);

	List<TagEntity> findAllBySiteIdOrderByIdAsc(Long siteId);

	/**
	 * 按归一化名称"存在即不写"地创建标签：并发下两个同名词表只有一个能插入，另一个拿 0 行，
	 * 由上层再读一次拿到既有实体，不会把唯一约束冲突漏成 500。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			insert into site_tag (site_id, name, normalized_name, enabled, version, updated_by, updated_at)
			values (:siteId, :name, :normalizedName, :enabled, :version, :updatedBy, :updatedAt)
			on conflict (site_id, normalized_name) do nothing
			""", nativeQuery = true)
	int insertIfAbsent(@Param("siteId") Long siteId, @Param("name") String name,
			@Param("normalizedName") String normalizedName, @Param("enabled") boolean enabled,
			@Param("version") long version, @Param("updatedBy") long updatedBy,
			@Param("updatedAt") Instant updatedAt);

	/** 条件更新是乐观锁的落点：版本不是调用方看到的那一版时影响 0 行，由适配器翻成 409。 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update TagEntity tag
			   set tag.name = :name,
			       tag.normalizedName = :normalizedName,
			       tag.enabled = :enabled,
			       tag.version = :newVersion,
			       tag.updatedBy = :updatedBy,
			       tag.updatedAt = :updatedAt
			 where tag.siteId = :siteId
			   and tag.id = :id
			   and tag.version = :expectedVersion
			""")
	int revise(@Param("siteId") Long siteId, @Param("id") Long id,
			@Param("name") String name, @Param("normalizedName") String normalizedName,
			@Param("enabled") boolean enabled, @Param("newVersion") long newVersion,
			@Param("updatedBy") long updatedBy, @Param("updatedAt") Instant updatedAt,
			@Param("expectedVersion") long expectedVersion);

	@Query(value = """
			select coalesce(count(*), 0) from article_tag
			 where site_id = :siteId and tag_id = :tagId
			""", nativeQuery = true)
	long referenceCount(@Param("siteId") Long siteId, @Param("tagId") Long tagId);

	@Query(value = """
			select tag_id, count(*) from article_tag
			 where site_id = :siteId
			 group by tag_id
			""", nativeQuery = true)
	List<Object[]> referenceCounts(@Param("siteId") Long siteId);

	/**
	 * 合并第一步：把 source 的每条引用按 article_id 复制到 target，
	 * 同一文章已引用 target 时靠唯一约束去重（on conflict do nothing）。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			insert into article_tag (site_id, article_id, tag_id)
			select site_id, article_id, :targetTagId from article_tag
			 where site_id = :siteId and tag_id = :sourceTagId
			on conflict (site_id, article_id, tag_id) do nothing
			""", nativeQuery = true)
	int insertTransferredReferences(@Param("siteId") Long siteId,
			@Param("sourceTagId") Long sourceTagId, @Param("targetTagId") Long targetTagId);

	/** 合并第二步：删掉 source 的全部引用（与新引用的插入在同一事务里，回滚时一并撤销）。 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = "delete from article_tag where site_id = :siteId and tag_id = :sourceTagId",
			nativeQuery = true)
	int deleteSourceReferences(@Param("siteId") Long siteId, @Param("sourceTagId") Long sourceTagId);

	/**
	 * 删除和"仍有引用"在同一条语句里裁定：并发新增引用时 NOT EXISTS 落败、影响 0 行，
	 * 由应用层翻成 409，既不会留下悬空引用，也不会把外键冲突漏成 500。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			delete from site_tag
			 where site_id = :siteId
			   and id = :id
			   and not exists (
			       select 1 from article_tag ref
			        where ref.site_id = :siteId and ref.tag_id = :id)
			""", nativeQuery = true)
	int deleteIfUnreferenced(@Param("siteId") Long siteId, @Param("id") Long id);

	@Query(value = """
			select tag.* from site_tag tag
			  join article_tag ref on ref.tag_id = tag.id
			 where ref.site_id = :siteId
			   and ref.article_id = :articleId
			 order by tag.id
			""", nativeQuery = true)
	List<TagEntity> findArticleTags(@Param("siteId") Long siteId, @Param("articleId") Long articleId);

	@Query(value = """
			select ref.article_id, tag.id, tag.name, tag.normalized_name, tag.enabled, tag.version,
			       tag.updated_by, tag.updated_at
			  from article_tag ref
			  join site_tag tag on tag.id = ref.tag_id
			 where ref.site_id = :siteId
			   and ref.article_id in (:articleIds)
			 order by ref.article_id, tag.id
			""", nativeQuery = true)
	List<Object[]> findTagsForArticles(@Param("siteId") Long siteId,
			@Param("articleIds") java.util.Collection<Long> articleIds);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = "delete from article_tag where site_id = :siteId and article_id = :articleId",
			nativeQuery = true)
	int deleteArticleTags(@Param("siteId") Long siteId, @Param("articleId") Long articleId);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			insert into article_tag (site_id, article_id, tag_id)
			select article.site_id, article.id, tag.id
			  from article article
			  join site_tag tag on tag.id = :tagId and tag.site_id = :siteId
			 where article.id = :articleId and article.site_id = :siteId
			on conflict (site_id, article_id, tag_id) do nothing
			""", nativeQuery = true)
	int insertArticleTag(@Param("siteId") Long siteId, @Param("articleId") Long articleId,
			@Param("tagId") Long tagId);
}
