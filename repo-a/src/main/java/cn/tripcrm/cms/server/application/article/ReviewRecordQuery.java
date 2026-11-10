package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.ArticleDomainException;

import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.ReviewRecord;
import cn.tripcrm.cms.server.domain.article.ReviewRecordRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 审核留痕的只读查询（工单 09）。每条留痕只增不改，因此这里只有读；
 * 账号 id 在这里换成用户名，领域只知道 id。非本站成员统一 404。
 */
@Service
public class ReviewRecordQuery {

	private final ArticleSiteAccess access;
	private final ArticleRepository articles;
	private final ReviewRecordRepository records;
	private final StaffAccountRepository accounts;

	public ReviewRecordQuery(ArticleSiteAccess access, ArticleRepository articles,
			ReviewRecordRepository records, StaffAccountRepository accounts) {
		this.access = access;
		this.articles = articles;
		this.records = records;
		this.accounts = accounts;
	}

	@Transactional(readOnly = true)
	public List<ReviewRecordView> list(String siteCode, long actorId, long articleId) {
		Site site = access.requireReviewPermission(siteCode, actorId, Permission.REVIEW_RECORD_READ);
		if (articles.findInSite(site.id(), articleId).isEmpty()) {
			throw new ArticleDomainException.NotFound(articleId);
		}
		List<ReviewRecord> found = records.findForArticle(site.id(), articleId);
		Map<Long, String> usernames = accounts
				.findAllById(found.stream().map(ReviewRecord::reviewerId).distinct().toList()).stream()
				.collect(Collectors.toMap(StaffAccount::id, StaffAccount::username));
		return found.stream()
				.map(record -> new ReviewRecordView(record.id(), record.reviewerId(),
						usernames.get(record.reviewerId()), record.conclusion().name(), record.reason(),
						record.submissionNote(), record.reviewedAt()))
				.toList();
	}

}
