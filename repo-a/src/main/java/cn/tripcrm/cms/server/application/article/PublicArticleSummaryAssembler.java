package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.application.media.PublicMediaUrls;
import cn.tripcrm.cms.server.domain.article.PublishedArticleSummary;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.tag.Tag;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 把仓储层的摘要行组装成卡片：一次批量取回所有标签，封面地址按站点前缀拼出。
 * 列表与首页共用同一份组装逻辑，避免两处字段漂移。
 */
@Component
public class PublicArticleSummaryAssembler {

	private final TagRepository tags;
	private final PublicMediaUrls mediaUrls;

	public PublicArticleSummaryAssembler(TagRepository tags, PublicMediaUrls mediaUrls) {
		this.tags = tags;
		this.mediaUrls = mediaUrls;
	}

	public List<PublicArticleListItem> assemble(Site site, List<PublishedArticleSummary> summaries) {
		if (summaries.isEmpty()) {
			return List.of();
		}
		List<Long> articleIds = summaries.stream().map(PublishedArticleSummary::articleId).toList();
		Map<Long, List<Tag>> tagsByArticle = tags.findTagsForArticles(site.id(), articleIds);
		return summaries.stream()
				.map(summary -> new PublicArticleListItem(summary.slug(), summary.title(),
						summary.summary(), summary.columnCode(),
						tagViews(tagsByArticle.getOrDefault(summary.articleId(), List.of())),
						summary.publishedAt(), summary.views(), summary.accessPolicy().name(),
						mediaUrls.coverUrl(site, summary.coverMediaId())))
				.toList();
	}

	private static List<PublicArticleListItem.TagView> tagViews(List<Tag> tags) {
		return tags.stream().map(tag -> new PublicArticleListItem.TagView(tag.id(), tag.name())).toList();
	}
}
