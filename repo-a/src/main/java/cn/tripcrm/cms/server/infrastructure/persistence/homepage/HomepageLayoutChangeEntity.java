package cn.tripcrm.cms.server.infrastructure.persistence.homepage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** homepage_layout_change 表的形状：只增不改的版式留痕。 */
@Entity
@Table(name = "homepage_layout_change")
public class HomepageLayoutChangeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "site_id", nullable = false)
	private Long siteId;

	@Column(name = "old_layout_json", columnDefinition = "text")
	private String oldLayoutJson;

	@Column(name = "new_layout_json", nullable = false, columnDefinition = "text")
	private String newLayoutJson;

	@Column(name = "changed_by", nullable = false)
	private long changedBy;

	@Column(name = "changed_at", nullable = false)
	private Instant changedAt;

	protected HomepageLayoutChangeEntity() {
	}

	static HomepageLayoutChangeEntity of(Long siteId, String oldLayoutJson, String newLayoutJson,
			long changedBy, Instant changedAt) {
		HomepageLayoutChangeEntity entity = new HomepageLayoutChangeEntity();
		entity.siteId = siteId;
		entity.oldLayoutJson = oldLayoutJson;
		entity.newLayoutJson = newLayoutJson;
		entity.changedBy = changedBy;
		entity.changedAt = changedAt;
		return entity;
	}
}
