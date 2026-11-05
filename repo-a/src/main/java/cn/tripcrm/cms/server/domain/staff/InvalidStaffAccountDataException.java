package cn.tripcrm.cms.server.domain.staff;

/** 账号数据不满足领域规则；field 与 code 直接变成 HTTP 的字段级错误。 */
public class InvalidStaffAccountDataException extends IllegalArgumentException {

	private final String field;
	private final String code;

	public InvalidStaffAccountDataException(String field, String code) {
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
