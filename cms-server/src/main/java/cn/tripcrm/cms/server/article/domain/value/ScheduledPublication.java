package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * 一次预约发布（GLOSSARY: ScheduledPublication）：审核通过时约定一个未来的发布时间。
 * 时间以 UTC 瞬时保存，站点时区只影响录入与展示，改时区绝不改变已存预约的触发时刻（ADR-0006）。
 * 合法区间为当前时间 +2 分钟到 +90 天：下限避免与 30 秒轮询赛跑，上限避免排到无法验证的将来。
 */
public record ScheduledPublication(Instant publishAt) {

	private static final Duration MINIMUM_LEAD = Duration.ofMinutes(2);
	private static final Duration MAXIMUM_LEAD = Duration.ofDays(90);

	public ScheduledPublication {
		Objects.requireNonNull(publishAt, "publishAt");
	}

	/** 校验并接受一个预约时间；越界时抛出带合法区间的异常，让调用方说明为什么被拒。 */
	public static ScheduledPublication withinWindow(Instant requested, Instant now) {
		Objects.requireNonNull(requested, "requested");
		Objects.requireNonNull(now, "now");
		Instant earliest = now.plus(MINIMUM_LEAD);
		Instant latest = now.plus(MAXIMUM_LEAD);
		if (requested.isBefore(earliest) || requested.isAfter(latest)) {
			throw new BusinessException(ArticleErrorCode.SCHEDULED_PUBLICATION_OUT_OF_WINDOW,
					earliest, latest);
		}
		return new ScheduledPublication(requested);
	}
}
