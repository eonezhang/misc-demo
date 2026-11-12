package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.ArticleContent;
import cn.tripcrm.cms.server.article.domain.EffectiveSeo;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.article.domain.SeoMetadata;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.tag.domain.Tag;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 文章读模型的组装：把两份状态、SEO 原值与兜底有效值、标签与警告拼成一份响应快照。
 * 用户名在这里补上，领域只知道账号 id。
 */
@Component
public class ArticleSnapshotAssembler {

	private final SiteArticlePolicies policies;
	private final StaffAccountRepository accounts;

	public ArticleSnapshotAssembler(SiteArticlePolicies policies, StaffAccountRepository accounts) {
		this.policies = policies;
		this.accounts = accounts;
	}

	public ArticleSnapshot assemble(Site site, LoadedArticle loaded, List<Tag> attached,
			List<ArticleSnapshot.Warning> warnings) {
		Article article = loaded.article();
		Revision revision = loaded.revision();
		ArticleContent content = revision.content();
		SeoMetadata seo = content.seo();
		EffectiveSeo effective = seo.effective(content.title(), policies.siteName(site), content.summary());
		String authorUsername = accounts.findById(article.authorId())
				.map(StaffAccount::username)
				.orElse(null);
		String lastModifiedBy = accounts.findById(article.updatedBy())
				.map(StaffAccount::username)
				.orElse(null);
		List<ArticleSnapshot.TagView> tagViews = attached.stream()
				.map(tag -> new ArticleSnapshot.TagView(tag.id(), tag.name()))
				.toList();
		ArticleSnapshot.SubmissionView submission = submissionOf(revision);
		return new ArticleSnapshot(article.id(), article.slug(), content.title(), content.summary(),
				content.bodyMarkdown(), content.bodyHtml(), content.coverMediaId(),
				content.accessPolicy().name(), article.columnId(), tagViews,
				new ArticleSnapshot.SeoView(seo.title(), seo.description(), seo.keywords(),
						seo.shareImageMediaId(), effective.title(), effective.description()),
				article.publicationState().name(), revision.reviewState().name(), revision.publishAt(),
				article.version(), article.authorId(), authorUsername, lastModifiedBy, article.createdAt(), article.updatedAt(),
				submission,
				warnings);
	}

	private ArticleSnapshot.SubmissionView submissionOf(Revision revision) {
		if (revision.submittedAt() == null) {
			return null;
		}
		String submittedByUsername = revision.submittedBy() == null ? null
				: accounts.findById(revision.submittedBy()).map(StaffAccount::username).orElse(null);
		return new ArticleSnapshot.SubmissionView(revision.submittedAt(), revision.submittedBy(),
				submittedByUsername, revision.submissionNote());
	}
}
