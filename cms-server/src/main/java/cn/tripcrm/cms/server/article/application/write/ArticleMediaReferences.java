package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.article.domain.port.ArticleBodyRenderer;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.site.domain.Site;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 文章存量正文里的媒体占位解析：写响应、详情读取与审核队列共用同一套警告语义。 */
@Component
public class ArticleMediaReferences {

	private final ArticleBodyRenderer renderer;
	private final PublicMediaUrls mediaUrls;

	public ArticleMediaReferences(ArticleBodyRenderer renderer, PublicMediaUrls mediaUrls) {
		this.renderer = renderer;
		this.mediaUrls = mediaUrls;
	}

	public Set<Long> missingIds(Site site, String bodyHtml) {
		return mediaUrls.findMissingIds(site, renderer.mediaIdsIn(bodyHtml));
	}

	public List<ArticleSnapshot.Warning> warnings(Site site, String bodyHtml) {
		return warningsOf(missingIds(site, bodyHtml));
	}

	public Map<Long, List<ArticleSnapshot.Warning>> warningsByArticle(Site site, List<LoadedArticle> items) {
		if (items.isEmpty()) {
			return Map.of();
		}
		Map<Long, Set<Long>> referencesByArticle = new LinkedHashMap<>();
		Set<Long> allReferences = new LinkedHashSet<>();
		for (LoadedArticle item : items) {
			Set<Long> references = renderer.mediaIdsIn(item.revision().content().bodyHtml());
			referencesByArticle.put(item.article().id(), references);
			allReferences.addAll(references);
		}
		Set<Long> missing = mediaUrls.findMissingIds(site, allReferences);
		Map<Long, List<ArticleSnapshot.Warning>> warnings = new LinkedHashMap<>();
		for (Map.Entry<Long, Set<Long>> entry : referencesByArticle.entrySet()) {
			Set<Long> articleMissing = new LinkedHashSet<>(entry.getValue());
			articleMissing.retainAll(missing);
			warnings.put(entry.getKey(), warningsOf(articleMissing));
		}
		return warnings;
	}

	private static List<ArticleSnapshot.Warning> warningsOf(Set<Long> mediaIds) {
		return mediaIds.stream()
				.map(mediaId -> new ArticleSnapshot.Warning("MEDIA_NOT_FOUND", mediaId))
				.toList();
	}
}
