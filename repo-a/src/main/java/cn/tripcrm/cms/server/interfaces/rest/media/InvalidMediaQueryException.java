package cn.tripcrm.cms.server.interfaces.rest.media;

/** 媒体列表参数非法：字段级规则码，前端按 errors 映射本地化。 */
public class InvalidMediaQueryException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidMediaQueryException(String field, String code) {
		super("invalid media query: " + field + " " + code);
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
