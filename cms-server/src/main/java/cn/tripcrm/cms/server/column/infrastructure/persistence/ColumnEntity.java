package cn.tripcrm.cms.server.column.infrastructure.persistence;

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

/**
 * site_column 表的形状（V6__create_site_column.sql 是唯一权威）。
 * 领域类型 Column 与 jakarta.persistence.Column 同名，字段映射一律用全限定注解，
 * 让领域类型保持正常导入。
 */
@Entity
@Table(name = "site_column")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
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
}
