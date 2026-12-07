package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;

@Entity @Table(name="topic_revision") @Getter @Setter @NoArgsConstructor(access=AccessLevel.PROTECTED)
public class TopicRevisionEntity {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
	@Column(nullable=false) private Long siteId;
	@Column(nullable=false) private Long topicId;
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name="content_json",nullable=false,columnDefinition="jsonb") private String content;
	@Column(nullable=false) private String reviewState;
	private Instant submittedAt;
	private Long submittedBy;
	@Column(columnDefinition="text") private String submissionNote;
	private Instant publishAt;
	@Column(nullable=false) private long version;
	@Column(nullable=false) private boolean active;
	@Column(nullable=false) private Instant createdAt;
	@Column(nullable=false) private Instant updatedAt;
	@Column(nullable=false) private long updatedBy;
}
