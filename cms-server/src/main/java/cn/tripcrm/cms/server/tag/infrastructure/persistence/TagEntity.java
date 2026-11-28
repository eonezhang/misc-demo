package cn.tripcrm.cms.server.tag.infrastructure.persistence;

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

/** site_tag 表的形状（V7__create_site_tag.sql 是唯一权威）。 */
@Entity
@Table(name = "site_tag")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TagEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(nullable = false, length = 30)
	private String name;

	@Column(name = "normalized_name", nullable = false, length = 120)
	private String normalizedName;

	@Column(nullable = false)
	private boolean enabled;

	@Column(nullable = false)
	private long version;

	@Column(name = "updated_by", nullable = false)
	private long updatedBy;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
