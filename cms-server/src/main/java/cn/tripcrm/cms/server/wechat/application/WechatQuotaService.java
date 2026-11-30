package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;

import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishQuota;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** 按自然日统计本站成功提交的发布次数；微信不暴露剩余配额，这里只做本地记账。 */
@Service
public class WechatQuotaService {

	private final WechatSyncJobRepository jobs;
	private final WechatProperties properties;
	private final Clock clock;

	public WechatQuotaService(WechatSyncJobRepository jobs, WechatProperties properties, Clock clock) {
		this.jobs = jobs;
		this.properties = properties;
		this.clock = clock;
	}

	public WechatPublishQuota quota(Long siteId) {
		LocalDate today = LocalDate.now(clock);
		Instant startOfDay = today.atStartOfDay(ZoneOffset.UTC).toInstant();
		long used = jobs.countSuccessfulPublicationsSince(siteId, startOfDay);
		return new WechatPublishQuota(today, properties.defaultPublishLimit(),
				(int) Math.min(used, Integer.MAX_VALUE));
	}
}
