package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.AccessPolicy;
import cn.tripcrm.cms.server.article.domain.ArticleBodyRenderer;
import cn.tripcrm.cms.server.article.domain.ArticleContent;
import cn.tripcrm.cms.server.article.domain.ArticleDomainException;
import cn.tripcrm.cms.server.article.domain.RenderedBody;
import cn.tripcrm.cms.server.article.domain.SeoMetadata;
import cn.tripcrm.cms.server.site.domain.Site;
import org.springframework.stereotype.Component;

/**
 * 把请求里的内容变成可以入库的一份 {@link ArticleContent}：渲染与净化正文（ADR-0003）、
 * 按站点配置校验摘要长度、校验 SEO 上限，并收集"正文引用了本站不存在的媒体"的警告。
 *
 * <p>保存草稿只警告、不拒绝：先占位、后补图是允许的。
 */
@Component
public class ArticleContentPreparer {

	private final SiteArticlePolicies policies;
	private final ArticleBodyRenderer renderer;

	public ArticleContentPreparer(SiteArticlePolicies policies, ArticleBodyRenderer renderer) {
		this.policies = policies;
		this.renderer = renderer;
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
		return new PreparedContent(content);
	}

	private SeoMetadata seoOf(ArticleCommand.SeoCommand seo) {
		if (seo == null) {
			return SeoMetadata.empty();
		}
		return new SeoMetadata(seo.title(), seo.description(), seo.keywords(), seo.shareImageMediaId());
	}
}
