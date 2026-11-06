package cn.tripcrm.cms.server.domain.article;

/** 字段级文章校验问题：errors 的键是字段名，值是机器可读的规则码。 */
public class InvalidArticleDataException extends RuntimeException {

	private final String field;
	private final String reason;

	public InvalidArticleDataException(String field, String reason) {
		super(field + ": " + reason);
		this.field = field;
		this.reason = reason;
	}

	public String field() {
		return field;
	}

	public String reason() {
		return reason;
	}
}
