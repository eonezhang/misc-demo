package cn.tripcrm.cms.server.application.article;

/** 标签超过本站配置的上限：报错并说明上限，绝不静默截断。 */
public class TagLimitExceededException extends RuntimeException {

	private final int limit;
	private final int actual;

	public TagLimitExceededException(int limit, int actual) {
		super("at most " + limit + " tags per article, but " + actual + " were given");
		this.limit = limit;
		this.actual = actual;
	}

	public int limit() {
		return limit;
	}

	public int actual() {
		return actual;
	}
}
