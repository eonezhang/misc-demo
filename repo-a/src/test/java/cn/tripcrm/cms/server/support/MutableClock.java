package cn.tripcrm.cms.server.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** 测试用的可变时钟：只向前拨，永不后退。 */
public class MutableClock extends Clock {

	private final Instant start;
	private Duration elapsed = Duration.ZERO;

	public MutableClock(Instant start) {
		this.start = start;
	}

	@Override
	public ZoneId getZone() {
		return ZoneOffset.UTC;
	}

	@Override
	public Clock withZone(ZoneId zone) {
		return this;
	}

	@Override
	public Instant instant() {
		return start.plus(elapsed);
	}

	public void advance(Duration delta) {
		elapsed = elapsed.plus(delta);
	}
}
