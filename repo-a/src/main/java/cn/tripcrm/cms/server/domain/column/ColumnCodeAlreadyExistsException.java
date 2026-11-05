package cn.tripcrm.cms.server.domain.column;

/** 栏目标识在站点内已存在：由库的唯一约束裁定，统一回 409。 */
public class ColumnCodeAlreadyExistsException extends RuntimeException {

	private final String code;

	public ColumnCodeAlreadyExistsException(String code) {
		super("column code '" + code + "' already exists in this site");
		this.code = code;
	}

	public String code() {
		return code;
	}
}
