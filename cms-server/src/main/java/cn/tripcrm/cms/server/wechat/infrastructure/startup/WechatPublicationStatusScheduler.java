package cn.tripcrm.cms.server.wechat.infrastructure.startup;

import cn.tripcrm.cms.server.wechat.application.job.WechatPublicationStatusPoller;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 发布结果轮询与任务轮询共用开关；测试直接调用 poller，不依赖真实调度。 */
@Component
@ConditionalOnProperty(name = "cms.wechat.polling-enabled", havingValue = "true", matchIfMissing = true)
public class WechatPublicationStatusScheduler {

	private final WechatPublicationStatusPoller poller;

	public WechatPublicationStatusScheduler(WechatPublicationStatusPoller poller) {
		this.poller = poller;
	}

	@Scheduled(fixedDelayString = "${cms.wechat.publish-status-poll-interval-ms:30000}",
			initialDelayString = "${cms.wechat.publish-status-poll-interval-ms:30000}")
	public void poll() {
		poller.pollDue();
	}
}
