package cn.tripcrm.cms.server.domain.column;

/** 栏目在本站点不存在：他站的栏目与不存在的栏目表现一致，统一 404。 */
public class ColumnNotFoundException extends RuntimeException {

	private final Long columnId;

	public ColumnNotFoundException(Long columnId) {
		super("column " + columnId + " does not exist in this site");
		this.columnId = columnId;
	}

	/** 创建时引用的父栏目代码在本站不存在。 */
	public ColumnNotFoundException(String code) {
		super("no column with code '" + code + "' exists in this site");
		this.columnId = null;
	}

	public Long columnId() {
		return columnId;
	}
}
