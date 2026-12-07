package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;

@Entity @Table(name="published_topic_version") @Getter @Setter @NoArgsConstructor(access=AccessLevel.PROTECTED)
public class PublishedTopicVersionEntity {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
	@Column(nullable=false) private Long siteId;
	@Column(nullable=false) private Long topicId;
	@Column(nullable=false) private Long revisionId;
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name="content_json",nullable=false,columnDefinition="jsonb") private String content;
	@Column(nullable=false) private Instant publishedAt;
	private Instant supersededAt;
}
