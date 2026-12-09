package cn.tripcrm.cms.server.media.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MediaAssetJpaRepository
		extends JpaRepository<MediaAssetEntity, Long>, JpaSpecificationExecutor<MediaAssetEntity> {

	/** 已删除/停用的媒体不返回：对前后台都等同于不存在（工单 14）。 */
	Optional<MediaAssetEntity> findBySiteIdAndIdAndDeletedAtIsNull(Long siteId, Long id);

	/** 按站点批量加载未删除媒体，强制站点隔离谓词。 */
	List<MediaAssetEntity> findBySiteIdAndIdInAndDeletedAtIsNull(Long siteId, Collection<Long> ids);

	/**
	 * 引用即禁删（spec §媒体与存储）：软删一份媒体，当且仅当没有任何"未软删文章"的
	 * Revision 或 PublishedVersion 引用它。引用有三种形态：
	 * 封面 cover_media_id、SEO 分享图 seo_share_image_id（均为外键），以及正文 HTML 的
	 * {@code src="media://<id>"} / {@code poster="media://<id>"} 占位（与
	 * MarkdownArticleBodyRenderer.MEDIA_PLACEHOLDER 同一形状）。
	 *
	 * <p>占位用正则而不是字面量：写路径与读路径都用 {@code Long.parseLong} 解析 {@code \d+}，
	 * 因此 {@code media://012} 与 {@code media://12} 都指向 id 12。模式里的 {@code 0*} 覆盖前导零，
	 * 末尾引号与紧跟的 id 保证精确（不会把 media://12 误判成 media://123，也不会反过来）。
	 *
	 * <p>文章软删后 article.deleted_at 非空，其 Revision/PublishedVersion 行仍在库里但不再
	 * 计入引用，因此"文章软删后引用不再阻塞删除"成立；撤回只改 publication_state，行仍在，
	 * 引用依旧生效。历史（superseded）线上版本同样是"内容仍在库里"，一并计入。
	 * 检查与更新在同一条语句里，并发新增引用会让 NOT EXISTS 落败、影响 0 行。
	 * LIKE 粗筛在前：不含 media://<id>" 子串的正文直接跳过正则，避免每次删除全表跑 ~。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Transactional
	@Query(value = """
			update media_asset m
			   set deleted_at = :deletedAt
			 where m.site_id = :siteId
			   and m.id = :mediaId
			   and m.deleted_at is null
			   and not exists (
			       select 1 from article_revision r
			         join article a on a.id = r.article_id
			        where r.site_id = :siteId
			          and a.deleted_at is null
			          and ( r.cover_media_id = :mediaId
			             or r.seo_share_image_id = :mediaId
			             or (r.body_html like :likePattern
			                 and (r.body_html ~ :srcPattern or r.body_html ~ :posterPattern)) )
			   )
			   and not exists (
			       select 1 from published_version p
			         join article a on a.id = p.article_id
			        where p.site_id = :siteId
			          and a.deleted_at is null
			          and ( p.cover_media_id = :mediaId
			             or p.seo_share_image_id = :mediaId
			             or (p.body_html like :likePattern
			                 and (p.body_html ~ :srcPattern or p.body_html ~ :posterPattern)) )
			   )
			   and not exists (
			       select 1 from topic_media_reference r
			         join topic_revision tr on r.owner_type = 'REVISION' and tr.id = r.owner_id
			         join topic t on t.id = tr.topic_id and t.deleted_at is null
			        where r.site_id = :siteId and r.media_id = :mediaId
			   )
			   and not exists (
			       select 1 from topic_media_reference r
			         join published_topic_version pv on r.owner_type = 'PUBLISHED_VERSION' and pv.id = r.owner_id
			         join topic t on t.id = pv.topic_id and t.deleted_at is null
			        where r.site_id = :siteId and r.media_id = :mediaId
			   )
			""", nativeQuery = true)
	int softDeleteIfUnreferenced(@Param("siteId") Long siteId, @Param("mediaId") Long mediaId,
			@Param("deletedAt") Instant deletedAt, @Param("srcPattern") String srcPattern,
			@Param("posterPattern") String posterPattern, @Param("likePattern") String likePattern);
}
