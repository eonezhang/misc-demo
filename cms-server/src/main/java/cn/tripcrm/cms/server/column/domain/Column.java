package cn.tripcrm.cms.server.column.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Instant;
import java.util.Objects;

/**
 * 栏目聚合根：站点内唯一标识（slug 规则，跨站点可重复）、名称 ≤50、排序、启停。
 * 树最多两层，深度由创建时的父栏目裁定；不支持改挂父栏目，树结构只在创建时生长。
 * 停用只翻转自己的 enabled 标志——其下文章的可访问性不受影响（工单 05 不变式）。
 * 不可变，且不含任何框架类型。规范构造器供持久化映射还原；新建请使用 {@link #create}。
 */
public record Column(Long id, Long siteId, String code, String name, Long parentId, int sortOrder,
		boolean enabled, long version, long updatedBy, Instant updatedAt) {

	// 与 V6__create_site_column.sql 的列宽一致：在领域边界挡住超长输入，
	// 免得它落到数据库变成完整性错误、被误判成 409 或漏成 500。
	public static final int MIN_CODE_LENGTH = ColumnCode.MIN_LENGTH;
	public static final int MAX_CODE_LENGTH = ColumnCode.MAX_LENGTH;
	public static final int MAX_NAME_LENGTH = ColumnName.MAX_LENGTH;
	public static final int MAX_DEPTH = 2;

	// 与文章 slug 同一条规则（4–80、小写字母数字与连字符）：栏目标识同样进前台 URL。
	public static final String CODE_REGEX = ColumnCode.REGEX;

	public Column {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(code, "code");
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(updatedAt, "updatedAt");
	}

	/** 新建栏目：默认启用，版本从 1 开始。父栏目非空时必须是顶层栏目，否则树超过两层。 */
	public static Column create(Long siteId, String code, String name, Column parent, int sortOrder,
			long actorId, Instant createdAt) {
		Objects.requireNonNull(siteId, "siteId");
		if (parent != null && parent.parentId() != null) {
			throw new BusinessException(ColumnErrorCode.COLUMN_TREE_TOO_DEEP, MAX_DEPTH);
		}
		Long parentId = parent == null ? null : Objects.requireNonNull(parent.id(), "parent id");
		return new Column(null, siteId, requireCode(code), requireName(name), parentId, sortOrder,
				true, 1, actorId, Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 乐观并发：只有 expectedVersion 等于当前版本才允许推进；标识与名称的规则在每次编辑时同样成立。 */
	public Column revise(String newCode, String newName, int newSortOrder, boolean newEnabled,
			long expectedVersion, long editorId, Instant editedAt) {
		if (expectedVersion != version) {
			throw new BusinessException(ColumnErrorCode.COLUMN_VERSION_CONFLICT, id, version, updatedBy);
		}
		return new Column(id, siteId, requireCode(newCode), requireName(newName), parentId, newSortOrder,
				newEnabled, version + 1, editorId, Objects.requireNonNull(editedAt, "editedAt"));
	}

	/** 停用是编辑的一个特例：只翻转 enabled，身份与其余状态原样保留。 */
	public Column disable(long expectedVersion, long editorId, Instant editedAt) {
		return revise(code, name, sortOrder, false, expectedVersion, editorId, editedAt);
	}

	/** 只有不含任何文章且不含子栏目的空栏目才允许物理删除。 */
	public void ensureNoArticles(boolean hasArticles) {
		if (hasArticles) {
			throw new BusinessException(ColumnErrorCode.COLUMN_HAS_ARTICLES);
		}
	}

	private static String requireCode(String code) {
		return new ColumnCode(code).value();
	}

	private static String requireName(String name) {
		return new ColumnName(name).value();
	}
}
