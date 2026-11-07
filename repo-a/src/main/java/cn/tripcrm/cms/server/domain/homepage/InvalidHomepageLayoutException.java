package cn.tripcrm.cms.server.domain.homepage;

/** 首页版式或某个模块违反自身规则；field 与 code 供接口层组成字段级错误体。 */
public class InvalidHomepageLayoutException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidHomepageLayoutException(String field, String code) {
		super(field + " is invalid: " + code);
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
