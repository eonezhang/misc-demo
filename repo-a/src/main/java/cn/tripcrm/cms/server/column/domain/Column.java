package cn.tripcrm.cms.server.column.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 栏目聚合根：站点内唯一标识（slug 规则，跨站点可重复）、名称 ≤50、排序、启停。
 * 树最多两层，深度由创建时的父栏目裁定；不支持改挂父栏目，树结构只在创建时生长。
 * 停用只翻转自己的 enabled 标志——其下文章的可访问性不受影响（工单 05 不变式）。
 * 不可变，且不含任何框架类型。
 */
public final class Column {

	// 与 V6__create_site_column.sql 的列宽一致：在领域边界挡住超长输入，
	// 免得它落到数据库变成完整性错误、被误判成 409 或漏成 500。
	private static final int MIN_CODE_LENGTH = 4;
	private static final int MAX_CODE_LENGTH = 80;
	private static final int MAX_NAME_LENGTH = 50;
	public static final int MAX_DEPTH = 2;

	// 与文章 slug 同一条规则（4–80、小写字母数字与连字符）：栏目标识同样进前台 URL。
	private static final Pattern CODE_PATTERN = Pattern.compile("^[a-z0-9]+(?:-[a-z0-9]+)*$");

	private final Long id;
	private final Long siteId;
	private final String code;
	private final String name;
	private final Long parentId;
	private final int sortOrder;
	private final boolean enabled;
	private final long version;
	private final long updatedBy;
	private final Instant updatedAt;

	private Column(Long id, Long siteId, String code, String name, Long parentId, int sortOrder,
			boolean enabled, long version, long updatedBy, Instant updatedAt) {
		this.id = id;
		this.siteId = siteId;
		this.code = code;
		this.name = name;
		this.parentId = parentId;
		this.sortOrder = sortOrder;
		this.enabled = enabled;
		this.version = version;
		this.updatedBy = updatedBy;
		this.updatedAt = updatedAt;
	}

	/** 新建栏目：默认启用，版本从 1 开始。父栏目非空时必须是顶层栏目，否则树超过两层。 */
	public static Column create(Long siteId, String code, String name, Column parent, int sortOrder,
			long actorId, Instant createdAt) {
		Objects.requireNonNull(siteId, "siteId");
		if (parent != null && parent.parentId() != null) {
			throw new ColumnDomainException.TreeTooDeep(MAX_DEPTH);
		}
		Long parentId = parent == null ? null : Objects.requireNonNull(parent.id(), "parent id");
		return new Column(null, siteId, requireCode(code), requireName(name), parentId, sortOrder,
				true, 1, actorId, Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 从存储里还原出来的栏目。 */
	public static Column stored(Long id, Long siteId, String code, String name, Long parentId,
			int sortOrder, boolean enabled, long version, long updatedBy, Instant updatedAt) {
		return new Column(Objects.requireNonNull(id, "id"), Objects.requireNonNull(siteId, "siteId"),
				requireCode(code), requireName(name), parentId, sortOrder, enabled, version, updatedBy,
				Objects.requireNonNull(updatedAt, "updatedAt"));
	}

	/** 乐观并发：只有 expectedVersion 等于当前版本才允许推进；标识与名称的规则在每次编辑时同样成立。 */
	public Column revise(String newCode, String newName, int newSortOrder, boolean newEnabled,
			long expectedVersion, long editorId, Instant editedAt) {
		if (expectedVersion != version) {
			throw new ColumnDomainException.VersionConflict(expectedVersion, version, updatedBy);
		}
		return new Column(id, siteId, requireCode(newCode), requireName(newName), parentId, newSortOrder,
				newEnabled, version + 1, editorId, Objects.requireNonNull(editedAt, "editedAt"));
	}

	/** 停用是编辑的一个特例：只翻转 enabled，身份与其余状态原样保留。 */
	public Column disable(long expectedVersion, long editorId, Instant editedAt) {
		return revise(code, name, sortOrder, false, expectedVersion, editorId, editedAt);
	}

	private static String requireCode(String code) {
		if (code == null || code.isBlank()) {
			throw new ColumnDomainException.InvalidData("code", "CODE_REQUIRED");
		}
		String trimmed = code.trim();
		if (trimmed.length() < MIN_CODE_LENGTH || trimmed.length() > MAX_CODE_LENGTH
				|| !CODE_PATTERN.matcher(trimmed).matches()) {
			throw new ColumnDomainException.InvalidData("code", "CODE_INVALID_FORMAT");
		}
		return trimmed;
	}

	private static String requireName(String name) {
		if (name == null || name.isBlank()) {
			throw new ColumnDomainException.InvalidData("name", "NAME_REQUIRED");
		}
		String trimmed = name.trim();
		if (trimmed.length() > MAX_NAME_LENGTH) {
			throw new ColumnDomainException.InvalidData("name", "NAME_TOO_LONG");
		}
		return trimmed;
	}

	public Long id() {
		return id;
	}

	public Long siteId() {
		return siteId;
	}

	public String code() {
		return code;
	}

	public String name() {
		return name;
	}

	public Long parentId() {
		return parentId;
	}

	public int sortOrder() {
		return sortOrder;
	}

	public boolean enabled() {
		return enabled;
	}

	public long version() {
		return version;
	}

	public long updatedBy() {
		return updatedBy;
	}

	public Instant updatedAt() {
		return updatedAt;
	}
}
