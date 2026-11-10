package cn.tripcrm.cms.server.domain.tag;

/**
 * 标签领域异常聚合定义（Java 25 密封层次结构）。
 */
public abstract sealed class TagDomainException extends RuntimeException {

	protected TagDomainException(String message) {
		super(message);
	}

	/** 标签字段违反规则：字段与机器可读的规则码由 HTTP 层回给前端。 */
	public static final class InvalidData extends TagDomainException {
		private final String field;
		private final String reason;

		public InvalidData(String field, String reason) {
			super("tag field '" + field + "' breaks its rules: " + reason);
			this.field = field;
			this.reason = reason;
		}

		public String field() {
			return field;
		}

		public String reason() {
			return reason;
		}
	}

	/** 停用标签不可再被新引用选中、也不能作为合并目标。 */
	public static final class Deactivated extends TagDomainException {
		private final String name;

		public Deactivated(String name) {
			super("tag '" + name + "' is deactivated and cannot be selected for new references or used as a merge target");
			this.name = name;
		}

		public String name() {
			return name;
		}
	}

	/** 仍有文章引用这个标签：禁止物理删除，只能停用。 */
	public static final class HasReferences extends TagDomainException {
		private final Long tagId;

		public HasReferences(Long tagId) {
			super("tag " + tagId + " is still referenced and can only be deactivated");
			this.tagId = tagId;
		}

		public Long tagId() {
			return tagId;
		}
	}

	/** 归一化名称在站点内已存在（改名撞名或并发创建时落败的一方）。 */
	public static final class NormalizedNameConflict extends TagDomainException {
		private final String normalizedName;

		public NormalizedNameConflict(String normalizedName) {
			super("a tag with normalized name '" + normalizedName + "' already exists in this site");
			this.normalizedName = normalizedName;
		}

		public String normalizedName() {
			return normalizedName;
		}
	}

	/** 本站内找不到这个标签。跨站点视角由成员关系先一步挡成 404（SITE_NOT_FOUND）。 */
	public static final class NotFound extends TagDomainException {
		private final Long tagId;

		public NotFound(Long tagId) {
			super("tag " + tagId + " does not exist in this site");
			this.tagId = tagId;
		}

		public NotFound(String tagSlug) {
			super("tag '" + tagSlug + "' does not exist in this site");
			this.tagId = null;
		}

		public Long tagId() {
			return tagId;
		}
	}

	/** 标签已被别人改过：对方版本号与最后修改人由 HTTP 层回给调用方。 */
	public static final class VersionConflict extends TagDomainException {
		private final long expectedVersion;
		private final long currentVersion;
		private final Long lastModifiedBy;

		public VersionConflict(long expectedVersion, long currentVersion, Long lastModifiedBy) {
			super("tag is at version " + currentVersion + ", not the expected " + expectedVersion);
			this.expectedVersion = expectedVersion;
			this.currentVersion = currentVersion;
			this.lastModifiedBy = lastModifiedBy;
		}

		public long expectedVersion() {
			return expectedVersion;
		}

		public long currentVersion() {
			return currentVersion;
		}

		public Long lastModifiedBy() {
			return lastModifiedBy;
		}
	}
}
