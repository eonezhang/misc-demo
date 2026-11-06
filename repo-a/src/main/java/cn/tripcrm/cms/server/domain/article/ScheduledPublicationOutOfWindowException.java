package cn.tripcrm.cms.server.domain.article;

import java.time.Instant;

/**
 * 预约时间落在合法区间之外：早于当前时间 +2 分钟或晚于 +90 天（ADR-0006）。
 * 异常携带校验时刻算出的区间边界，响应可以据此说明合法区间而不是只给一句"不合法"。
 */
public class ScheduledPublicationOutOfWindowException extends RuntimeException {

	private final Instant earliest;
	private final Instant latest;

	public ScheduledPublicationOutOfWindowException(Instant earliest, Instant latest) {
		super("scheduled publication must be between " + earliest + " and " + latest);
		this.earliest = earliest;
		this.latest = latest;
	}

	public Instant earliest() {
		return earliest;
	}

	public Instant latest() {
		return latest;
	}
}
