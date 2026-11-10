package cn.tripcrm.cms.server.interfaces.rest.tag;

/** 标签请求体的字段级错误：errors 的键是字段名，值是机器可读的规则码。 */
public class InvalidTagRequestException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidTagRequestException(String field, String code) {
		super("tag request field '" + field + "' breaks its rules: " + code);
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
