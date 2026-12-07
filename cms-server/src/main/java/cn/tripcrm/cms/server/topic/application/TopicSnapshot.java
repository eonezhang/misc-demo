package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.topic.domain.*;
import java.time.Instant;
import java.util.List;

public record TopicSnapshot(long id, TopicContent content, TopicPublicationState publicationState,
		TopicReviewState reviewState, long version, long authorId, String authorUsername, Instant createdAt, Instant updatedAt,
		Instant publishedAt, Instant publishAt, Long submittedBy, Instant submittedAt, String submissionNote,
		boolean active, TopicContent publishedContent, List<TopicWarning> warnings) {
	public static TopicSnapshot of(LoadedTopic loaded, String authorUsername, TopicContent published, List<TopicWarning> warnings) {
		return new TopicSnapshot(loaded.topic().id(), loaded.revision().content(), loaded.topic().publicationState(), loaded.revision().reviewState(),
			loaded.topic().version(), loaded.topic().authorId(), authorUsername, loaded.topic().createdAt(), loaded.topic().updatedAt(), loaded.topic().publishedAt(),
			loaded.revision().publishAt(),loaded.revision().submittedBy(),loaded.revision().submittedAt(),loaded.revision().submissionNote(),loaded.revision().active(),published,warnings);
	}
	public record TopicWarning(String code,Long referenceId) {}
}
