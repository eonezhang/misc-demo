package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.ArticleContent;
import cn.tripcrm.cms.server.article.domain.EffectiveSeo;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.article.domain.SeoMetadata;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.tag.domain.Tag;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 文章读模型的组装深模块：把两份状态、活动 Revision 标志、SEO 原值与兜底有效值、封面完整 URL、
 * 标签与警告拼成一份响应快照。支持集合级批量装载以消除审核队列的 N+1 查库。
 */
@Component
public class ArticleSnapshotAssembler {

	private final SiteArticlePolicies policies;
	private final StaffAccountRepository accounts;
	private final TagRepository tags;
	private final PublicMediaUrls mediaUrls;
	private final ArticleMediaReferences mediaReferences;

	public ArticleSnapshotAssembler(SiteArticlePolicies policies, StaffAccountRepository accounts,
			TagRepository tags, PublicMediaUrls mediaUrls, ArticleMediaReferences mediaReferences) {
		this.policies = policies;
		this.accounts = accounts;
		this.tags = tags;
		this.mediaUrls = mediaUrls;
		this.mediaReferences = mediaReferences;
	}

	public ArticleSnapshot assemble(Site site, LoadedArticle loaded, List<Tag> attached) {
		Map<Long, String> usernames = usernamesOf(List.of(loaded));
		String coverMediaUrl = mediaUrls.coverUrl(site, loaded.revision().content().coverMediaId());
		List<ArticleSnapshot.Warning> warnings = mediaReferences.warnings(
				site, loaded.revision().content().bodyHtml());
		return build(loaded, policies.siteName(site), attached, coverMediaUrl, usernames, warnings);
	}

	/** 批量组装审核队列或文章集合：一次性批量装载全部标签、用户名与封面地址。 */
	public List<ArticleSnapshot> assembleAll(Site site, List<LoadedArticle> items) {
		if (items.isEmpty()) {
			return List.of();
		}
		String siteName = policies.siteName(site);
		List<Long> articleIds = items.stream().map(item -> item.article().id()).toList();
		Map<Long, List<Tag>> tagsByArticle = tags.findTagsForArticles(site.id(), articleIds);
		Map<Long, String> usernames = usernamesOf(items);
		Map<Long, String> coverUrls = mediaUrls.coverUrls(site,
				items.stream().map(item -> item.revision().content().coverMediaId()).toList());
		Map<Long, List<ArticleSnapshot.Warning>> warningsByArticle =
				mediaReferences.warningsByArticle(site, items);
		return items.stream()
				.map(loaded -> {
					Long coverId = loaded.revision().content().coverMediaId();
					return build(loaded, siteName,
							tagsByArticle.getOrDefault(loaded.article().id(), List.of()),
							coverId == null ? null : coverUrls.get(coverId),
							usernames,
							warningsByArticle.getOrDefault(loaded.article().id(), List.of()));
				})
				.toList();
	}

	private ArticleSnapshot build(LoadedArticle loaded, String siteName, List<Tag> attached,
			String coverMediaUrl, Map<Long, String> usernames, List<ArticleSnapshot.Warning> warnings) {
		Article article = loaded.article();
		Revision revision = loaded.revision();
		ArticleContent content = revision.content();
		SeoMetadata seo = content.seo();
		EffectiveSeo effective = seo.effective(content.title(), siteName, content.summary());
		List<ArticleSnapshot.TagView> tagViews = attached.stream()
				.map(tag -> new ArticleSnapshot.TagView(tag.id(), tag.name()))
				.toList();
		ArticleSnapshot.SubmissionView submission = revision.submittedAt() == null ? null
				: new ArticleSnapshot.SubmissionView(revision.submittedAt(), revision.submittedBy(),
						revision.submittedBy() == null ? null : usernames.get(revision.submittedBy()),
						revision.submissionNote());
		return new ArticleSnapshot(article.id(), article.slug(), content.title(), content.summary(),
				content.bodyMarkdown(), content.bodyHtml(), content.coverMediaId(), coverMediaUrl,
				content.accessPolicy().name(), article.columnId(), tagViews,
				new ArticleSnapshot.SeoView(seo.title(), seo.description(), seo.keywords(),
						seo.shareImageMediaId(), effective.title(), effective.description()),
				article.publicationState().name(), revision.reviewState().name(), revision.publishAt(),
				loaded.hasActiveRevision(), loaded.slugImmutable(),
				article.version(), article.authorId(), usernames.get(article.authorId()),
				usernames.get(article.updatedBy()), article.createdAt(), article.updatedAt(),
				submission, warnings);
	}

	private Map<Long, String> usernamesOf(List<LoadedArticle> items) {
		Set<Long> accountIds = new LinkedHashSet<>();
		for (LoadedArticle loaded : items) {
			accountIds.add(loaded.article().authorId());
			accountIds.add(loaded.article().updatedBy());
			if (loaded.revision().submittedBy() != null) {
				accountIds.add(loaded.revision().submittedBy());
			}
		}
		if (accountIds.isEmpty()) {
			return Map.of();
		}
		return accounts.findAllById(List.copyOf(accountIds)).stream()
				.collect(Collectors.toMap(StaffAccount::id, StaffAccount::username, (first, _) -> first));
	}
}
