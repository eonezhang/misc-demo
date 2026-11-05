package cn.tripcrm.cms.server.domain.column;

/** 还有子栏目的栏目不允许物理删除：先处理子栏目，或改为停用。 */
public class ColumnHasChildrenException extends RuntimeException {

	private final String code;

	public ColumnHasChildrenException(String code) {
		super("column '" + code + "' still has sub-columns and cannot be deleted");
		this.code = code;
	}

	public String code() {
		return code;
	}
}
