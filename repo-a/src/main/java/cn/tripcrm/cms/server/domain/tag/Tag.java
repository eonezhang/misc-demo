package cn.tripcrm.cms.server.domain.tag;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * 标签聚合根（GLOSSARY: Tag）：站点内按"归一化名称"唯一，开放词表由 EDITOR 在挂标签时创造。
 * 归一化 = 去首尾空白 + 大小写不敏感（{@link Locale#ROOT}，避免本地化大小写漂移）；
 * 不做同义词与繁简归一。名字只存在标签这一处，文章按 tag id 引用，因此改名对所有引用即时可见。
 * 不可变，不含任何框架类型。
 */
public final class Tag {

	// 与 V7__create_site_tag.sql 的列宽一致：在领域边界挡住超长输入。
	private static final int MAX_NAME_LENGTH = 30;

	private final Long id;
	private final Long siteId;
	private final String name;
	private final String normalizedName;
	private final boolean enabled;
	private final long version;
	private final long updatedBy;
	private final Instant updatedAt;

	private Tag(Long id, Long siteId, String name, String normalizedName, boolean enabled, long version,
			long updatedBy, Instant updatedAt) {
		this.id = id;
		this.siteId = siteId;
		this.name = name;
		this.normalizedName = normalizedName;
		this.enabled = enabled;
		this.version = version;
		this.updatedBy = updatedBy;
		this.updatedAt = updatedAt;
	}

	/** 新建标签：启用，版本从 1 开始。显示名去掉首尾空白但保留内部大小写与空白。 */
	public static Tag create(Long siteId, String rawName, long actorId, Instant createdAt) {
		Objects.requireNonNull(siteId, "siteId");
		String name = validatedName(rawName);
		return new Tag(null, siteId, name, normalize(name), true, 1, actorId,
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 从存储里还原出来的标签。 */
	public static Tag stored(Long id, Long siteId, String name, String normalizedName, boolean enabled,
			long version, long updatedBy, Instant updatedAt) {
		return new Tag(Objects.requireNonNull(id, "id"), Objects.requireNonNull(siteId, "siteId"),
				Objects.requireNonNull(name, "name"), Objects.requireNonNull(normalizedName, "normalizedName"),
				enabled, version, updatedBy, Objects.requireNonNull(updatedAt, "updatedAt"));
	}

	/**
	 * 校验并归一化一个名字：先挡住空白与超长，再去首尾空白 + 小写。
	 * 用 {@code strip()}（Unicode 空白）而不是 {@code trim()}，用 {@link Locale#ROOT} 而不是默认 locale。
	 */
	public static String normalized(String rawName) {
		return normalize(validatedName(rawName));
	}

	/** 改名：身份（id/站点）不变，名字与归一化结果更新，版本 +1；名字规则在每次编辑时同样成立。 */
	public Tag rename(String newName, long expectedVersion, long editorId, Instant editedAt) {
		return advance(validatedName(newName), enabled, expectedVersion, editorId, editedAt);
	}

	/** 停用是编辑的一个特例：只翻转 enabled，身份与名字原样保留。 */
	public Tag disable(long expectedVersion, long editorId, Instant editedAt) {
		return advance(name, false, expectedVersion, editorId, editedAt);
	}

	/** 不产生新状态的写动作（如物理删除）也必须先过版本关。 */
	public void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new TagDomainException.VersionConflict(expectedVersion, version, updatedBy);
		}
	}

	private Tag advance(String newName, boolean newEnabled, long expectedVersion, long editorId,
			Instant editedAt) {
		requireVersion(expectedVersion);
		return new Tag(id, siteId, newName, normalize(newName), newEnabled, version + 1, editorId,
				Objects.requireNonNull(editedAt, "editedAt"));
	}

	private static String validatedName(String rawName) {
		if (rawName == null || rawName.isBlank()) {
			throw new TagDomainException.InvalidData("name", "NAME_REQUIRED");
		}
		String trimmed = rawName.strip();
		if (trimmed.codePointCount(0, trimmed.length()) > MAX_NAME_LENGTH) {
			throw new TagDomainException.InvalidData("name", "NAME_TOO_LONG");
		}
		return trimmed;
	}

	private static String normalize(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	public Long id() {
		return id;
	}

	public Long siteId() {
		return siteId;
	}

	public String name() {
		return name;
	}

	public String normalizedName() {
		return normalizedName;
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
