package cn.tripcrm.cms.server.wechat.infrastructure;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.value.PublicationState;
import cn.tripcrm.cms.server.article.domain.PublishedArticle;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.wechat.application.port.WechatArticleSourcePort;
import cn.tripcrm.cms.server.wechat.application.support.WechatPublicUrlProvider;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** 跨 feature 只经文章领域端口读取线上快照；不碰文章模块的持久化或控制器内部。 */
@Component
public class ArticleSourceAdapter implements WechatArticleSourcePort {

	private final ArticleRepository articles;
	private final PublishedArticleRepository published;
	private final WechatPublicUrlProvider publicUrls;

	public ArticleSourceAdapter(ArticleRepository articles, PublishedArticleRepository published,
			WechatPublicUrlProvider publicUrls) {
		this.articles = articles;
		this.published = published;
		this.publicUrls = publicUrls;
	}

	@Override
	public Optional<WechatArticleSource> findPublished(Long siteId, long articleId) {
		Optional<cn.tripcrm.cms.server.article.domain.LoadedArticle> loaded = articles.findInSite(siteId, articleId);
		if (loaded.isEmpty() || loaded.get().article().publicationState() != PublicationState.PUBLISHED) {
			return Optional.empty();
		}
		Optional<PublishedArticle> current = published.findCurrentByArticleId(siteId, articleId);
		if (current.isEmpty()) {
			return Optional.empty();
		}
		Article article = loaded.get().article();
		ArticleContent content = current.get().version().content();
		String baseUrl = publicUrls.baseUrl(siteId);
		String publicUrl = baseUrl == null || article.slug() == null
				? null : baseUrl + "/articles/" + article.slug();
		return Optional.of(new WechatArticleSource(siteId, articleId, article.version(), article.updatedBy(),
				article.slug(), content.title(), content.summary(), content.bodyHtml(), content.coverMediaId(),
				content.accessPolicy().name(), publicUrl));
	}
}
