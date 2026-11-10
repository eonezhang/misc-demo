package cn.tripcrm.cms.server.interfaces.rest.article;

/** 审核请求本身不合法（结论不是 APPROVE / REJECT）：400，字段级错误码。 */
public class InvalidArticleReviewRequestException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidArticleReviewRequestException(String field, String code) {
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
