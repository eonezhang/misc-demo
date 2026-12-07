package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.site.application.SiteContext;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.topic.application.dto.PublicTopicView;
import cn.tripcrm.cms.server.topic.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class PublicTopicQuery {
	private final TopicRepository topics;
	private final PublicTopicRenderer renderer;
	private final PublicMediaUrls mediaUrls;
	private final TopicPublicCache cache;

	public PublicTopicQuery(TopicRepository topics, PublicTopicRenderer renderer, PublicMediaUrls mediaUrls,
			TopicPublicCache cache) {
		this.topics = topics;
		this.renderer = renderer;
		this.mediaUrls = mediaUrls;
		this.cache = cache;
	}

	@Transactional(readOnly = true)
	public PublicTopicView detail(String slug) {
		Site site = SiteContext.currentSite();
		PublishedTopicVersion published = cache.read(site.id(), slug, () -> topics.findPublic(site.id(), slug)
				.orElseThrow(() -> new BusinessException(TopicErrorCode.TOPIC_NOT_FOUND)));
		return renderer.render(site, published.topicId(), slug, published.publishedAt(), published.content());
	}

	@Transactional(readOnly = true)
	public PageResponse<PublicTopicView.Summary> list(int page, int size) {
		Site site = SiteContext.currentSite();
		TopicRepository.PublicTopicPage result = topics.listPublic(site.id(), page, size);
		List<PublishedTopicVersion> rows = result.items();
		List<Long> coverIds = rows.stream().map(row -> row.content().coverMediaId()).filter(id -> id != null).toList();
		Map<Long, String> urls = mediaUrls.coverUrls(site, coverIds);
		List<PublicTopicView.Summary> items = rows.stream()
				.map(row -> new PublicTopicView.Summary(row.topicId(), row.content().slug(), row.content().title(),
						row.content().summary(), row.content().coverMediaId() == null ? null : urls.get(row.content().coverMediaId()), row.publishedAt()))
				.toList();
		return PageResponse.of(items, result.total(), page, size);
	}
}
