package cn.tripcrm.cms.server.domain.column;

/**
 * 栏目领域异常聚合定义（Java 25 密封层次结构）。
 */
public abstract sealed class ColumnDomainException extends RuntimeException {

	protected ColumnDomainException(String message) {
		super(message);
	}

	/** 栏目标识在站点内已存在：由库的唯一约束裁定，统一回 409。 */
	public static final class CodeAlreadyExists extends ColumnDomainException {
		private final String code;

		public CodeAlreadyExists(String code) {
			super("column code '" + code + "' already exists in this site");
			this.code = code;
		}

		public String code() {
			return code;
		}
	}

	/** 栏目下已经有文章（含软删的历史文章）时禁止物理删除；把文章移走或改为停用该栏目。 */
	public static final class HasArticles extends ColumnDomainException {
		private final String code;

		public HasArticles(String code) {
			super("column " + code + " still has articles and can only be deactivated");
			this.code = code;
		}

		public String code() {
			return code;
		}
	}

	/** 还有子栏目的栏目不允许物理删除：先处理子栏目，或改为停用。 */
	public static final class HasChildren extends ColumnDomainException {
		private final String code;

		public HasChildren(String code) {
			super("column '" + code + "' still has sub-columns and cannot be deleted");
			this.code = code;
		}

		public String code() {
			return code;
		}
	}

	/** 栏目在本站点不存在：他站的栏目与不存在的栏目表现一致，统一 404。 */
	public static final class NotFound extends ColumnDomainException {
		private final Long columnId;

		public NotFound(Long columnId) {
			super("column " + columnId + " does not exist in this site");
			this.columnId = columnId;
		}

		public NotFound(String code) {
			super("no column with code '" + code + "' exists in this site");
			this.columnId = null;
		}

		public Long columnId() {
			return columnId;
		}
	}

	/** 树被要求长出第三层：创建被拒并说明原因。 */
	public static final class TreeTooDeep extends ColumnDomainException {
		private final int maxDepth;

		public TreeTooDeep(int maxDepth) {
			super("a column tree nests at most " + maxDepth + " levels");
			this.maxDepth = maxDepth;
		}

		public int maxDepth() {
			return maxDepth;
		}
	}

	/** 栏目已被别人改过：对方版本号与最后修改人由 HTTP 层回给调用方。 */
	public static final class VersionConflict extends ColumnDomainException {
		private final long expectedVersion;
		private final long currentVersion;
		private final Long lastModifiedBy;

		public VersionConflict(long expectedVersion, long currentVersion, Long lastModifiedBy) {
			super("column is at version " + currentVersion + ", not the expected " + expectedVersion);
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

	/** 栏目字段违反规则：字段与机器可读的规则码由 HTTP 层回给前端。 */
	public static final class InvalidData extends ColumnDomainException {
		private final String field;
		private final String reason;

		public InvalidData(String field, String reason) {
			super("column field '" + field + "' breaks its rules: " + reason);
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
}
