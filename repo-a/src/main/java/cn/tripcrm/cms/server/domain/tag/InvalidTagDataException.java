package cn.tripcrm.cms.server.domain.tag;

/** 标签字段违反规则：字段与机器可读的规则码由 HTTP 层回给前端。 */
public class InvalidTagDataException extends RuntimeException {

	private final String field;
	private final String reason;

	public InvalidTagDataException(String field, String reason) {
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
