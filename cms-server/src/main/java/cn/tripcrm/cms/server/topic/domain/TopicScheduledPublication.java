package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** 专题预约沿用全站统一的 UTC 瞬时与预约窗口，但保留 Topic 的错误契约。 */
public record TopicScheduledPublication(Instant publishAt) {
	private static final Duration MINIMUM_LEAD = Duration.ofMinutes(2);
	private static final Duration MAXIMUM_LEAD = Duration.ofDays(90);

	public TopicScheduledPublication {
		Objects.requireNonNull(publishAt, "publishAt");
	}

	public static TopicScheduledPublication withinWindow(Instant requested, Instant now) {
		Objects.requireNonNull(requested, "requested");
		Objects.requireNonNull(now, "now");
		Instant earliest = now.plus(MINIMUM_LEAD);
		Instant latest = now.plus(MAXIMUM_LEAD);
		if (requested.isBefore(earliest) || requested.isAfter(latest)) {
			throw new BusinessException(TopicErrorCode.TOPIC_SCHEDULED_PUBLICATION_OUT_OF_WINDOW,
					earliest, latest);
		}
		return new TopicScheduledPublication(requested);
	}
}
