package cn.tripcrm.cms.server.article.application.query;

import cn.tripcrm.cms.server.article.application.dto.ReviewRecordView;
import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.ReviewRecord;
import cn.tripcrm.cms.server.article.domain.repository.ReviewRecordRepository;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 审核留痕的只读查询（工单 09）。每条留痕只增不改，因此这里只有读；
 * 账号 id 在这里换成用户名，领域只知道 id。非本站成员统一 404。
 */
@Service
public class ReviewRecordQuery {

	private final SiteContextAuthorizer authorizer;
	private final ArticleRepository articles;
	private final ReviewRecordRepository records;
	private final StaffUsernameResolver usernameResolver;

	public ReviewRecordQuery(SiteContextAuthorizer authorizer, ArticleRepository articles,
			ReviewRecordRepository records, StaffUsernameResolver usernameResolver) {
		this.authorizer = authorizer;
		this.articles = articles;
		this.records = records;
		this.usernameResolver = usernameResolver;
	}

	@Transactional(readOnly = true)
	public List<ReviewRecordView> list(String siteCode, long actorId, long articleId) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.REVIEW_RECORD_READ);
		if (articles.findInSite(site.id(), articleId).isEmpty()) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_NOT_FOUND);
		}
		List<ReviewRecord> found = records.findForArticle(site.id(), articleId);
		Map<Long, String> usernames = usernameResolver.resolveAll(
				found.stream().map(ReviewRecord::reviewerId).toList());
		return found.stream()
				.map(record -> new ReviewRecordView(record.id(), record.reviewerId(),
						usernames.get(record.reviewerId()), record.conclusion().name(), record.reason(),
						record.submissionNote(), record.reviewedAt()))
				.toList();
	}
}
