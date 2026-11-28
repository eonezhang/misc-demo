package cn.tripcrm.cms.server.homepage.infrastructure.persistence;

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

/** homepage_layout 表的形状（V13__homepage_layout.sql 是唯一权威）。 */
@Entity
@Table(name = "homepage_layout")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HomepageLayoutEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "layout_json", nullable = false, columnDefinition = "text")
	private String layoutJson;

	@Column(nullable = false)
	private long version;

	@Column(name = "updated_by", nullable = false)
	private long updatedBy;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
