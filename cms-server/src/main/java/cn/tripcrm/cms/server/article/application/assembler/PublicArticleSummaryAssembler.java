package cn.tripcrm.cms.server.article.application.assembler;

import cn.tripcrm.cms.server.article.application.dto.PublicArticleListItem;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSummary;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.tag.domain.Tag;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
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
		Map<Long, String> coverUrls = mediaUrls.coverUrls(site,
				summaries.stream().map(PublishedArticleSummary::coverMediaId).toList());
		return summaries.stream()
				.map(summary -> new PublicArticleListItem(summary.slug(), summary.title(),
						summary.summary(), summary.columnCode(),
						tagViews(tagsByArticle.getOrDefault(summary.articleId(), List.of())),
						summary.publishedAt(), summary.views(), summary.accessPolicy().name(),
						summary.coverMediaId() == null ? null : coverUrls.get(summary.coverMediaId())))
				.toList();
	}

	private static List<PublicArticleListItem.TagView> tagViews(List<Tag> tags) {
		return tags.stream().map(tag -> new PublicArticleListItem.TagView(tag.id(), tag.name())).toList();
	}
}
