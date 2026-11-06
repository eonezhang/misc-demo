package cn.tripcrm.cms.server.domain.article;

import java.util.Optional;

/**
 * 出站端口：线上版本的持久化。当前生效版本每篇文章至多一份，发布时旧的自动降为历史；
 * 只保留一份历史快照，不提供全量版本列表（spec §内容模型）。
 */
public interface PublishedArticleRepository {

	/** 按站点 + slug 读取当前生效的线上版本；未上线、已撤回、已软删的文章视为不存在。 */
	Optional<PublishedArticle> findCurrentBySlug(Long siteId, String slug);

	/** 把这份内容变成当前生效版本：原当前版本降为历史，再旧的快照被清掉。 */
	PublishedVersion publish(PublishedVersion version);
}
