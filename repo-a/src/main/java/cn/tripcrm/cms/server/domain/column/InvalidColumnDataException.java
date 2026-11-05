package cn.tripcrm.cms.server.domain.column;

/** 栏目字段违反规则：字段与机器可读的规则码由 HTTP 层回给前端。 */
public class InvalidColumnDataException extends RuntimeException {

	private final String field;
	private final String reason;

	public InvalidColumnDataException(String field, String reason) {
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
