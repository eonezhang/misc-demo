package cn.tripcrm.cms.server.interfaces.rest.site;

/** 请求体缺字段（例如没有 expectedVersion）：字段级错误码与值校验走同一个错误体形状。 */
public class InvalidSiteConfigRequestException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidSiteConfigRequestException(String field, String code) {
		super("site config request field '" + field + "' rejected: " + code);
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
