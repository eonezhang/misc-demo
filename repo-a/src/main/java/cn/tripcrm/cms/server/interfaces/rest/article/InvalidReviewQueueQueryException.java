package cn.tripcrm.cms.server.interfaces.rest.article;

/** 审核队列的查询参数越界：状态、排序字段或分页不在白名单内。 */
public class InvalidReviewQueueQueryException extends RuntimeException {

	private final String field;
	private final String code;

	public InvalidReviewQueueQueryException(String field, String code) {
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
