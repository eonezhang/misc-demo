package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.media.domain.MediaAsset;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.media.domain.MediaCategory;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.topic.domain.*;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class TopicPublishValidator {
	private final MediaAssetRepository media;
	private final TopicContentPreparer preparer;
	public TopicPublishValidator(MediaAssetRepository media,TopicContentPreparer preparer) { this.media=media;this.preparer=preparer; }
	public void validate(Site site,TopicContent content) {
		if(content.slug()==null||content.title().isBlank()||content.blocks().isEmpty()) { invalid("requiredFields"); }
		Map<Long,MediaAsset> assets=media.findAllInSite(site.id(),preparer.mediaIds(content));
		requireImage(assets,content.coverMediaId());
		requireImage(assets,content.seo().shareImageMediaId());
		for(ContentBlock block:content.blocks()) {
			switch(block) {
				case ContentBlock.Hero b -> {
					if(b.title().isBlank()) invalid("heroTitle");
					if(b.imageMediaId()!=null&&(b.imageAlt()==null||b.imageAlt().isBlank())) invalid("mediaAlternative");
					requireImage(assets,b.imageMediaId());
					requireComplete(b.links());
				}
				case ContentBlock.RichText b when b.bodyMarkdown().isBlank() -> invalid("richTextBody");
				case ContentBlock.Media b -> {
					if(b.items().isEmpty()) invalid("mediaItems");
					for(ContentBlock.Media.Item item:b.items()) {
						if(item.mediaId()==null||item.alt()==null||item.alt().isBlank()) invalid("mediaAlternative");
						MediaAsset asset=assets.get(item.mediaId());
						if(asset!=null&&!List.of(MediaCategory.IMAGE,MediaCategory.VIDEO).contains(asset.category())) invalid("mediaType");
						if(item.link()!=null&&!item.link().completeForPublication()) invalid("incompleteLink");
					}
				}
				case ContentBlock.ArticleList b when b.articleIds().isEmpty() -> invalid("articleIds");
				case ContentBlock.Promotion b -> {
					if(b.cards().isEmpty()) invalid("promotionCards");
					for(PromotionCard card:b.cards()) {
						requireAlternativeAndImage(assets,card.mediaId(),card.alt());
						if(card.link()!=null&&!card.link().completeForPublication()) invalid("incompleteLink");
					}
				}
				case ContentBlock.ActionGroup b -> {
					if(b.links().isEmpty()) invalid("actionLinks");
					requireComplete(b.links());
				}
				default -> {}
			}
		}
	}
	private void requireAlternativeAndImage(Map<Long,MediaAsset> assets,Long id,String alt) {
		if(id==null) return;
		if(alt==null||alt.isBlank()) invalid("mediaAlternative");
		requireImage(assets,id);
	}
	private static void requireImage(Map<Long,MediaAsset> assets,Long id) {
		MediaAsset asset=id==null?null:assets.get(id);
		if(asset!=null&&asset.category()!=MediaCategory.IMAGE) invalid("mediaType");
	}
	private static void requireComplete(List<TopicLink> links) {
		if(links.stream().anyMatch(link->!link.completeForPublication())) invalid("incompleteLink");
	}
	private static void invalid(String reason) { throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT,reason); }
}
