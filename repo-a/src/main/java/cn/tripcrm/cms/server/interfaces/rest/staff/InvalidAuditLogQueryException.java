package cn.tripcrm.cms.server.interfaces.rest.staff;

/** 审计日志分页参数越界。 */
public class InvalidAuditLogQueryException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidAuditLogQueryException(String field, String code) {
		super(field + ": " + code);
		this.field = field;
		this.code = code;
	}

	public String field() {
		return field;
	}

	public String code() {
		return code;
	}
}
