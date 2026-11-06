package cn.tripcrm.cms.server.domain.article;

/**
 * 请求作废或执行的预约并不存在：这份内容没有待执行的预约时间，或它的审核阶段已不再是被通过。
 * 与版本冲突不同，这是状态机问题，因此单独成类型而不是假装成字段校验失败。
 */
public class ScheduledPublicationNotPendingException extends RuntimeException {

	private final ReviewState reviewState;
	private final boolean scheduled;

	public ScheduledPublicationNotPendingException(ReviewState reviewState, boolean scheduled) {
		super("no pending scheduled publication in " + reviewState + " (scheduled=" + scheduled + ")");
		this.reviewState = reviewState;
		this.scheduled = scheduled;
	}

	public ReviewState reviewState() {
		return reviewState;
	}

	public boolean scheduled() {
		return scheduled;
	}
}
