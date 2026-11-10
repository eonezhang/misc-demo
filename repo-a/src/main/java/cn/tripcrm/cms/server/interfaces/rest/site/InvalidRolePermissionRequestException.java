package cn.tripcrm.cms.server.interfaces.rest.site;

/** 角色映射请求本身不成立（例如缺少 permissions 字段）；field 与 code 进入统一错误体。 */
public class InvalidRolePermissionRequestException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidRolePermissionRequestException(String field, String code) {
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
