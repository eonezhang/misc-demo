package cn.tripcrm.cms.server.article.domain.repository;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.article.domain.query.ReviewQueueCriteria;
import cn.tripcrm.cms.server.article.domain.query.ReviewQueuePage;
import java.util.List;
import java.util.Optional;

/**
 * 出站端口：文章与其 Revision 的持久化。隔离由仓储层强制——每个查询都必须带站点谓词，
 * 不依赖调用方自觉（spec §运行时）。
 */
public interface ArticleRepository {

	/** 按站点 + 文章 id 读取，软删的文章视为不存在。 */
	Optional<LoadedArticle> findInSite(Long siteId, Long articleId);

	/** 批量核验站内未软删文章，供其他内容功能构造受控引用。 */
	List<Long> findExistingIds(Long siteId, List<Long> articleIds);

	/** 插入文章与它的第一份 Revision，返回带生成 id 的两者。 */
	LoadedArticle insert(Article article, Revision revision);

	/** 仅当库里版本仍是 expectedVersion 时推进；否则抛出版本冲突。 */
	LoadedArticle revise(Article revised, Revision revision, long expectedVersion);

	/**
	 * 审核类状态迁移：文章与 Revision 的版本、审核状态、提交信息在同一次条件更新里推进。
	 * 版本落后（别人先审了或先撤回了）时抛出版本冲突，不做自动合并。
	 */
	LoadedArticle transition(Article article, Revision revision, long expectedVersion);

	/** Persist a new active revision while retaining completed historical revisions. */
	LoadedArticle insertRevision(Article article, Revision revision, long expectedArticleVersion);


	ReviewQueuePage findReviewQueue(Long siteId, ReviewQueueCriteria criteria, int page, int size);

	/** 软删终态：只写领域对象已算好的 deleted_at 与推进后的版本；版本过期即 409。 */
	void softDelete(Article deleted, long expectedVersion);

	/**
	 * 阅读计数原子 +1，返回推进后的值。纯计数不参与乐观锁、不经缓存；
	 * 只在成功返回正文时调用，被遮蔽成摘要的访问不计。
	 */
	long recordView(Long siteId, Long articleId);
}
