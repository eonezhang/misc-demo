package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.ArticleDomainException;

import cn.tripcrm.cms.server.article.domain.AccessPolicy;
import cn.tripcrm.cms.server.article.domain.ArticleBodyRenderer;
import cn.tripcrm.cms.server.article.domain.ArticleContent;
import cn.tripcrm.cms.server.article.domain.RenderedBody;
import cn.tripcrm.cms.server.article.domain.SeoMetadata;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.site.domain.Site;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * 把请求里的内容变成可以入库的一份 {@link ArticleContent}：渲染与净化正文（ADR-0003）、
 * 按站点配置校验摘要长度、校验 SEO 上限，并收集"正文引用了本站不存在的媒体"的警告。
 *
 * <p>保存草稿只警告、不拒绝：先占位、后补图是允许的。媒体本期只有"存在与否"这一种可观察状态，
 * 不存在于本站（含指向别站点）即视为坏引用；停用/删除的语义由工单 14 引入。
 */
@Component
public class ArticleContentPreparer {

	private final SiteArticlePolicies policies;
	private final ArticleBodyRenderer renderer;
	private final MediaAssetRepository media;

	public ArticleContentPreparer(SiteArticlePolicies policies, ArticleBodyRenderer renderer,
			MediaAssetRepository media) {
		this.policies = policies;
		this.renderer = renderer;
		this.media = media;
	}

	public PreparedContent prepare(Site site, ArticleCommand command) {
		String markdown = command.bodyMarkdown() == null ? "" : command.bodyMarkdown();
		RenderedBody rendered = renderer.render(markdown);
		String summary = command.summary() == null ? "" : command.summary();
		int summaryMaxLength = policies.summaryMaxLength(site);
		if (summary.codePointCount(0, summary.length()) > summaryMaxLength) {
			throw new ArticleDomainException.InvalidData("summary", "SUMMARY_TOO_LONG");
		}
		ArticleContent content = new ArticleContent(command.title(), summary, markdown, rendered.html(),
				command.coverMediaId(), AccessPolicy.fromCode(command.accessPolicy()), seoOf(command.seo()));
		return new PreparedContent(content, mediaWarnings(site, rendered.mediaIds()));
	}

	private SeoMetadata seoOf(ArticleCommand.SeoCommand seo) {
		if (seo == null) {
			return SeoMetadata.empty();
		}
		return new SeoMetadata(seo.title(), seo.description(), seo.keywords(), seo.shareImageMediaId());
	}

	private List<ArticleSnapshot.Warning> mediaWarnings(Site site, Set<Long> mediaIds) {
		List<ArticleSnapshot.Warning> warnings = new ArrayList<>();
		for (Long mediaId : new TreeSet<>(mediaIds)) {
			if (media.findInSite(site.id(), mediaId).isEmpty()) {
				warnings.add(new ArticleSnapshot.Warning("MEDIA_NOT_FOUND", mediaId));
			}
		}
		return List.copyOf(warnings);
	}
}
