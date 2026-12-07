package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name="topic_review_record") @Getter @Setter @NoArgsConstructor(access=AccessLevel.PROTECTED)
public class TopicReviewRecordEntity {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
	@Column(nullable=false) private Long siteId;
	@Column(nullable=false) private Long topicId;
	@Column(nullable=false) private Long revisionId;
	@Column(nullable=false) private long revisionVersion;
	@Column(nullable=false) private long actorId;
	@Column(nullable=false) private String conclusion;
	@Column(columnDefinition="text") private String reason;
	private String publicationType;
	@Column(nullable=false) private Instant createdAt;
}
