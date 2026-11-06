package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.LoadedArticle;
import cn.tripcrm.cms.server.domain.article.ReviewQueueCriteria;
import cn.tripcrm.cms.server.domain.article.ReviewQueuePage;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 审核队列的只读查询（工单 09）。默认只列待审内容、按提交时间倒序；每项都带完整正文与
 * 渲染后的 HTML，审核人看到的因此与将来上线的是同一份冻结内容。后台读不经过前台计数。
 */
@Service
public class ReviewQueueQuery {

	private final ArticleSiteAccess access;
	private final ArticleRepository articles;
	private final TagRepository tags;
	private final ArticleSnapshotAssembler snapshots;

	public ReviewQueueQuery(ArticleSiteAccess access, ArticleRepository articles, TagRepository tags,
			ArticleSnapshotAssembler snapshots) {
		this.access = access;
		this.articles = articles;
		this.tags = tags;
		this.snapshots = snapshots;
	}

	@Transactional(readOnly = true)
	public ReviewQueueView list(String siteCode, long actorId, ReviewQueueCriteria criteria, int page,
			int size) {
		Site site = access.requirePermission(siteCode, actorId, Permission.ARTICLE_READ_ANY);
		ReviewQueuePage result = articles.findReviewQueue(site.id(), criteria, page, size);
		List<ArticleSnapshot> items = result.items().stream()
				.map(loaded -> snapshotOf(site, loaded))
				.toList();
		return new ReviewQueueView(items, result.total());
	}

	private ArticleSnapshot snapshotOf(Site site, LoadedArticle loaded) {
		return snapshots.assemble(site, loaded, tags.findArticleTags(site.id(), loaded.article().id()),
				List.of());
	}

}
