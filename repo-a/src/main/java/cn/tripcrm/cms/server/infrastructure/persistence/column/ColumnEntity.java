package cn.tripcrm.cms.server.infrastructure.persistence.column;

import cn.tripcrm.cms.server.domain.column.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * site_column 表的形状（V6__create_site_column.sql 是唯一权威）。
 * 领域类型 Column 与 jakarta.persistence.Column 同名，字段映射一律用全限定注解，
 * 让领域类型保持正常导入。
 */
@Entity
@Table(name = "site_column")
public class ColumnEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@jakarta.persistence.Column(name = "site_id", nullable = false)
	private Long siteId;

	@jakarta.persistence.Column(name = "column_code", nullable = false, length = 80)
	private String columnCode;

	@jakarta.persistence.Column(nullable = false, length = 50)
	private String name;

	@jakarta.persistence.Column(name = "parent_id")
	private Long parentId;

	@jakarta.persistence.Column(name = "sort_order", nullable = false)
	private int sortOrder;

	@jakarta.persistence.Column(nullable = false)
	private boolean enabled;

	@jakarta.persistence.Column(nullable = false)
	private long version;

	@jakarta.persistence.Column(name = "updated_by", nullable = false)
	private long updatedBy;

	@jakarta.persistence.Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected ColumnEntity() {
	}

	static ColumnEntity from(Column column) {
		ColumnEntity entity = new ColumnEntity();
		entity.id = column.id();
		entity.siteId = column.siteId();
		entity.columnCode = column.code();
		entity.name = column.name();
		entity.parentId = column.parentId();
		entity.sortOrder = column.sortOrder();
		entity.enabled = column.enabled();
		entity.version = column.version();
		entity.updatedBy = column.updatedBy();
		entity.updatedAt = column.updatedAt();
		return entity;
	}

	Column toDomain() {
		return Column.stored(id, siteId, columnCode, name, parentId, sortOrder, enabled, version,
				updatedBy, updatedAt);
	}

	long version() {
		return version;
	}

	long updatedBy() {
		return updatedBy;
	}
}
