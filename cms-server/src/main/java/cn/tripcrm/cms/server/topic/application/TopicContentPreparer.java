package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.article.domain.port.ArticleBodyRenderer;
import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.topic.domain.*;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Set;

@Component
public class TopicContentPreparer {
	private final ArticleBodyRenderer renderer;
	private final PublicMediaUrls mediaUrls;
	private final ArticleRepository articles;
	public TopicContentPreparer(ArticleBodyRenderer renderer,PublicMediaUrls mediaUrls,ArticleRepository articles) { this.renderer=renderer;this.mediaUrls=mediaUrls;this.articles=articles; }
	public TopicContent prepare(Site site,TopicCommand command) {
		TopicContent content=command.content();
		List<Section> sections=content.sections().stream().map(s->new Section(s.key(),s.layout(),render(s.primary()),render(s.secondary()),s.background())).toList();
		TopicContent rendered=new TopicContent(content.title(),Topic.validateSlug(command.slug()),content.summary(),content.coverMediaId(),content.presentation(),sections,content.seo());
		return rendered;
	}
	public static List<Long> articleIds(TopicContent content) {
		return content.blocks().stream().flatMap(TopicContentPreparer::referencedArticleIds).distinct().toList();
	}
	private static java.util.stream.Stream<Long> referencedArticleIds(ContentBlock block) {
		java.util.stream.Stream<TopicLink> links=switch(block) {
			case ContentBlock.Hero b -> b.links().stream();
			case ContentBlock.ActionGroup b -> b.links().stream();
			case ContentBlock.Media b -> b.items().stream().map(ContentBlock.Media.Item::link).filter(java.util.Objects::nonNull);
			case ContentBlock.Promotion b -> b.cards().stream().map(PromotionCard::link).filter(java.util.Objects::nonNull);
			default -> java.util.stream.Stream.<TopicLink>of();
		};
		java.util.stream.Stream<Long> linked=links.filter(link->"ARTICLE".equals(link.kind())).map(TopicLink::articleId).filter(java.util.Objects::nonNull);
		return block instanceof ContentBlock.ArticleList list
				? java.util.stream.Stream.concat(list.articleIds().stream(),linked) : linked;
	}
	private ContentBlock render(ContentBlock block) { return block instanceof ContentBlock.RichText text ? text.rendered(renderer.render(text.bodyMarkdown()).html()) : block; }
	public void validateReferences(Site site,TopicContent content) {
		for(TopicSnapshot.TopicWarning warning:warnings(site,content)) {
			throw new BusinessException("MEDIA_NOT_FOUND".equals(warning.code())
					?TopicErrorCode.TOPIC_MEDIA_NOT_FOUND:TopicErrorCode.TOPIC_ARTICLE_NOT_FOUND,warning.referenceId());
		}
	}
	public List<TopicSnapshot.TopicWarning> warnings(Site site,TopicContent content) {
		java.util.List<TopicSnapshot.TopicWarning> warnings=new java.util.ArrayList<>();
		mediaUrls.findMissingIds(site,mediaIds(content)).forEach(id->warnings.add(new TopicSnapshot.TopicWarning("MEDIA_NOT_FOUND",id)));
		List<Long> ids=articleIds(content);
		Set<Long> existing=Set.copyOf(articles.findExistingIds(site.id(),ids));
		ids.stream().filter(id->!existing.contains(id)).forEach(id->warnings.add(new TopicSnapshot.TopicWarning("ARTICLE_NOT_FOUND",id)));
		return List.copyOf(warnings);
	}
	public List<Long> mediaIds(TopicContent content) {
		java.util.Set<Long> ids=new java.util.LinkedHashSet<>();
		if(content.coverMediaId()!=null) ids.add(content.coverMediaId()); if(content.seo().shareImageMediaId()!=null) ids.add(content.seo().shareImageMediaId());
		for(ContentBlock block:content.blocks()) {
			switch(block) {
				case ContentBlock.Hero b when b.imageMediaId()!=null -> ids.add(b.imageMediaId());
				case ContentBlock.Media b -> b.items().forEach(item->{if(item.mediaId()!=null)ids.add(item.mediaId());});
				case ContentBlock.Promotion b -> b.cards().forEach(item->{if(item.mediaId()!=null)ids.add(item.mediaId());});
				case ContentBlock.RichText b -> ids.addAll(renderer.mediaIdsIn(b.bodyHtml()));
				default -> {}
			}
		}
		return List.copyOf(ids);
	}
}
