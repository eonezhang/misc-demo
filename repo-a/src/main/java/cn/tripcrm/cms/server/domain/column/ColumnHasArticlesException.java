package cn.tripcrm.cms.server.domain.column;

/** 栏目下已经有文章（含软删的历史文章）时禁止物理删除；把文章移走或改为停用该栏目。 */
public class ColumnHasArticlesException extends RuntimeException {

	private final String code;

	public ColumnHasArticlesException(String code) {
		super("column " + code + " still has articles and can only be deactivated");
		this.code = code;
	}

	public String code() {
		return code;
	}
}
