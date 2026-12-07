package cn.tripcrm.cms.server.topic.interfaces;

import cn.tripcrm.cms.server.topic.application.TopicSnapshot;
import cn.tripcrm.cms.server.topic.domain.Section;
import cn.tripcrm.cms.server.topic.domain.TopicContent;
import cn.tripcrm.cms.server.topic.domain.TopicPresentation;
import cn.tripcrm.cms.server.topic.domain.TopicSeoMetadata;
import java.time.Instant;
import java.util.List;

public record TopicResponse(long id, String title, String slug, String summary, Long coverMediaId,
		TopicPresentation presentation, List<Section> sections, TopicSeoMetadata seo,
		String publicationState, String reviewState, long version, long authorId, String authorUsername, Instant createdAt,
		Instant updatedAt, Instant publishedAt, Instant publishAt, Long submittedBy, Instant submittedAt,
		String submissionNote, boolean active, TopicContent publishedContent,
		List<TopicSnapshot.TopicWarning> warnings) {}
