package cn.tripcrm.cms.server.application.article;

/** 前台查询参数不在白名单内（页码、每页条数、排序字段）；由字段与规则码构成错误体。 */
public class InvalidPublicArticleQueryException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidPublicArticleQueryException(String field, String code) {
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
