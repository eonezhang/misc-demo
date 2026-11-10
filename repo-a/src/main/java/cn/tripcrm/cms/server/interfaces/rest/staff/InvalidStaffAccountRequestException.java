package cn.tripcrm.cms.server.interfaces.rest.staff;

/** 账号请求本身不成立（缺少 expectedVersion 等）；field 与 code 进入统一错误体。 */
public class InvalidStaffAccountRequestException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidStaffAccountRequestException(String field, String code) {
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
