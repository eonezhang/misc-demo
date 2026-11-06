package cn.tripcrm.cms.server.domain.article;

import java.util.Optional;

/**
 * 出站端口：文章与其 Revision 的持久化。隔离由仓储层强制——每个查询都必须带站点谓词，
 * 不依赖调用方自觉（spec §运行时）。
 */
public interface ArticleRepository {

	/** 按站点 + 文章 id 读取，软删的文章视为不存在。 */
	Optional<LoadedArticle> findInSite(Long siteId, Long articleId);

	/** 插入文章与它的第一份 Revision，返回带生成 id 的两者。 */
	LoadedArticle insert(Article article, Revision revision);

	/** 仅当库里版本仍是 expectedVersion 时推进；否则抛出版本冲突。 */
	LoadedArticle revise(Article revised, Revision revision, long expectedVersion);
}
