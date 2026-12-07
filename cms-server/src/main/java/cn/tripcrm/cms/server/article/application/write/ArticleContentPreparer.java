package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.application.dto.ArticleCommand;
import cn.tripcrm.cms.server.article.application.dto.PreparedContent;
import cn.tripcrm.cms.server.article.domain.value.AccessPolicy;
import cn.tripcrm.cms.server.article.domain.port.ArticleBodyRenderer;
import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.article.domain.value.RenderedBody;
import cn.tripcrm.cms.server.article.domain.value.SeoMetadata;
import cn.tripcrm.cms.server.site.domain.Site;
import org.springframework.stereotype.Component;

/**
 * 把请求里的内容变成可以入库的一份 {@link ArticleContent}：渲染与净化正文（ADR-0003）、
 * 传给领域按站点配置校验摘要长度、校验 SEO 上限。
 *
 * <p>保存草稿只警告、不拒绝：先占位、后补图是允许的。
 */
@Component
public class ArticleContentPreparer {

	private final SiteArticleSettings settings;
	private final ArticleBodyRenderer renderer;

	public ArticleContentPreparer(SiteArticleSettings settings, ArticleBodyRenderer renderer) {
		this.settings = settings;
		this.renderer = renderer;
	}

	public PreparedContent prepare(Site site, ArticleCommand command) {
		String markdown = command.bodyMarkdown() == null ? "" : command.bodyMarkdown();
		RenderedBody rendered = renderer.render(markdown);
		String summary = command.summary() == null ? "" : command.summary();
		ArticleContent content = ArticleContent.create(command.title(), summary, markdown, rendered.html(),
				command.coverMediaId(), AccessPolicy.fromCode(command.accessPolicy()), seoOf(command.seo()),
				settings.summaryLimit(site));
		return new PreparedContent(content);
	}

	private SeoMetadata seoOf(ArticleCommand.SeoCommand seo) {
		if (seo == null) {
			return SeoMetadata.empty();
		}
		return new SeoMetadata(seo.title(), seo.description(), seo.keywords(), seo.shareImageMediaId());
	}
}
