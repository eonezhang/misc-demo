package cn.tripcrm.cms.server.article.domain.repository;

import cn.tripcrm.cms.server.article.domain.PublishedArticle;
import cn.tripcrm.cms.server.article.domain.PublishedVersion;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleFilter;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleList;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSummary;
import cn.tripcrm.cms.server.article.domain.value.PublishedVersionSnapshot;
import java.util.List;
import java.util.Optional;

/**
 * 出站端口：线上版本的持久化。当前生效版本每篇文章至多一份，发布时旧的自动降为历史；
 * 只保留一份历史快照，不提供全量版本列表（spec §内容模型）。
 */
public interface PublishedArticleRepository {

	/** 按站点 + slug 读取当前生效的线上版本。 */
	Optional<PublishedArticle> findCurrentBySlug(Long siteId, String slug);

	/** 按站点 + article id 读取线上快照，用于创建下一份 Revision。 */
	Optional<PublishedArticle> findCurrentByArticleId(Long siteId, Long articleId);

	/** 当前线上版本冻结时的结构属性，供后台结构化差异读取；没有生效版本时为空。 */
	Optional<PublishedVersionSnapshot> findCurrentSnapshot(Long siteId, Long articleId);



	/**
	 * 前台公开列表：只含已上线且未软删的文章，可按栏目集合、标签与标题片段筛选。
	 * 返回一页摘要与全部匹配数；排序只接受白名单枚举，适配器不会把调用方的字符串拼进 SQL。
	 */
	PublishedArticleList findPublished(Long siteId, PublishedArticleFilter filter);

	/** 按 id 集合读取当前已上线的摘要（首页精选模块用）；未上线、已撤回、已软删的 id 直接缺席。 */
	List<PublishedArticleSummary> findPublishedByIds(Long siteId, List<Long> articleIds);

	/** 把这份内容变成当前生效版本：原当前版本降为历史，再旧的快照被清掉。 */
	PublishedVersion publish(PublishedVersion version);
}
