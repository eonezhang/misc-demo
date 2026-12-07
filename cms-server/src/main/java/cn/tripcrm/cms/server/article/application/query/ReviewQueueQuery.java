package cn.tripcrm.cms.server.article.application.query;

import cn.tripcrm.cms.server.article.application.assembler.ArticleSnapshotAssembler;
import cn.tripcrm.cms.server.article.application.dto.ReviewQueueView;
import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.query.ReviewQueueCriteria;
import cn.tripcrm.cms.server.article.domain.query.ReviewQueuePage;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 审核队列的只读查询（工单 09）。默认只列待审内容、按提交时间倒序；每项都带完整正文与
 * 渲染后的 HTML，审核人看到的因此与将来上线的是同一份冻结内容。后台读不经过前台计数。
 */
@Service
public class ReviewQueueQuery {

	private final SiteContextAuthorizer authorizer;
	private final ArticleRepository articles;
	private final ArticleSnapshotAssembler snapshots;

	public ReviewQueueQuery(SiteContextAuthorizer authorizer, ArticleRepository articles,
			ArticleSnapshotAssembler snapshots) {
		this.authorizer = authorizer;
		this.articles = articles;
		this.snapshots = snapshots;
	}

	@Transactional(readOnly = true)
	public ReviewQueueView list(String siteCode, long actorId, ReviewQueueCriteria criteria, int page,
			int size) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_READ_ANY);
		ReviewQueuePage result = articles.findReviewQueue(site.id(), criteria, page, size);
		return new ReviewQueueView(snapshots.assembleAll(site, result.items()), result.total());
	}
}
