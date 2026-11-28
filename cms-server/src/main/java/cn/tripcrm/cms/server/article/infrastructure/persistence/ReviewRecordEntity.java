package cn.tripcrm.cms.server.article.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** review_record 表的形状（V10 是唯一权威）：一行一次审核动作，只增不改。 */
@Entity
@Table(name = "review_record")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewRecordEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "article_id", nullable = false)
	private Long articleId;

	@Column(name = "revision_id", nullable = false)
	private Long revisionId;

	@Column(name = "reviewer_id", nullable = false)
	private long reviewerId;

	@Column(nullable = false, length = 16)
	private String conclusion;

	@Column(columnDefinition = "text")
	private String reason;

	@Column(name = "submission_note", columnDefinition = "text")
	private String submissionNote;

	@Column(name = "reviewed_at", nullable = false)
	private Instant reviewedAt;
}
