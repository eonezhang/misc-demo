package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name="topic") @Getter @Setter @NoArgsConstructor(access=AccessLevel.PROTECTED)
public class TopicEntity {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
	@Column(nullable=false) private Long siteId;
	@Column(length=80) private String slug;
	@Column(nullable=false) private String publicationState;
	private Instant publishedAt;
	@Column(nullable=false) private long authorId;
	@Column(nullable=false) private long version;
	@Column(nullable=false) private long createdBy;
	@Column(nullable=false) private long updatedBy;
	@Column(nullable=false) private Instant createdAt;
	@Column(nullable=false) private Instant updatedAt;
	private Instant deletedAt;
}
