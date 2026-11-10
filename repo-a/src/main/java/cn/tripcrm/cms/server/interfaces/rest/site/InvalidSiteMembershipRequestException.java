package cn.tripcrm.cms.server.interfaces.rest.site;

/** 成员请求缺少账号或角色；field 与 code 进入统一错误体。 */
public class InvalidSiteMembershipRequestException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidSiteMembershipRequestException(String field, String code) {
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
