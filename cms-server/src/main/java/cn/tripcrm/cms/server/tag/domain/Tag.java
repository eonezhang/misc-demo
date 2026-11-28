package cn.tripcrm.cms.server.tag.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Instant;
import java.util.Objects;

/**
 * 标签聚合根（GLOSSARY: Tag）：站点内按"归一化名称"唯一，开放词表由 EDITOR 在挂标签时创造。
 * 归一化 = 去首尾空白 + 大小写不敏感（{@link java.util.Locale#ROOT}，避免本地化大小写漂移）；
 * 不做同义词与繁简归一。名字只存在标签这一处，文章按 tag id 引用，因此改名对所有引用即时可见。
 * 不可变，不含任何框架类型。规范构造器供持久化映射还原；新建请使用 {@link #create}。
 */
public record Tag(Long id, Long siteId, String name, String normalizedName, boolean enabled,
		long version, long updatedBy, Instant updatedAt) {

	// 与 V7__create_site_tag.sql 的列宽一致：在领域边界挡住超长输入。
	public static final int MAX_NAME_LENGTH = TagName.MAX_LENGTH;

	public Tag {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(normalizedName, "normalizedName");
		Objects.requireNonNull(updatedAt, "updatedAt");
	}

	/** 新建标签：启用，版本从 1 开始。显示名去掉首尾空白但保留内部大小写与空白。 */
	public static Tag create(Long siteId, String rawName, long actorId, Instant createdAt) {
		Objects.requireNonNull(siteId, "siteId");
		TagName tagName = TagName.of(rawName);
		return new Tag(null, siteId, tagName.display(), tagName.normalized(), true, 1, actorId,
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 改名：身份（id/站点）不变，名字与归一化结果更新，版本 +1；名字规则在每次编辑时同样成立。 */
	public Tag rename(String newName, long expectedVersion, long editorId, Instant editedAt) {
		TagName tagName = TagName.of(newName);
		return advance(tagName.display(), tagName.normalized(), enabled, expectedVersion, editorId, editedAt);
	}

	/** 合并前的领域不变式裁定与停用源标签：不能合并进自己，也不能合并进已停用的目标标签。 */
	public Tag mergeInto(Tag target, long expectedVersion, long actorId, Instant mergedAt) {
		Objects.requireNonNull(target, "target");
		if (Objects.equals(id, target.id())) {
			throw BusinessException.invalidField(TagErrorCode.INVALID_TAG_REQUEST, "targetTagId", "SAME_TAG");
		}
		target.requireSelectable();
		return disable(expectedVersion, actorId, mergedAt);
	}

	/** 校验标签处于启用状态，可供新文章绑定或作为合并目标。 */
	public void requireSelectable() {
		if (!enabled) {
			throw new BusinessException(TagErrorCode.TAG_DEACTIVATED);
		}
	}

	/** 停用是编辑的一个特例：只翻转 enabled，身份与名字原样保留。 */
	public Tag disable(long expectedVersion, long editorId, Instant editedAt) {
		return advance(name, normalizedName, false, expectedVersion, editorId, editedAt);
	}

	/** 不产生新状态的写动作（如物理删除）也必须先过版本关。 */
	public void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new BusinessException(TagErrorCode.TAG_VERSION_CONFLICT, id, version, updatedBy);
		}
	}

	private Tag advance(String newName, String newNormalizedName, boolean newEnabled, long expectedVersion,
			long editorId, Instant editedAt) {
		requireVersion(expectedVersion);
		return new Tag(id, siteId, newName, newNormalizedName, newEnabled, version + 1, editorId,
				Objects.requireNonNull(editedAt, "editedAt"));
	}
}
