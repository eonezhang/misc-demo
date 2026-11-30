package cn.tripcrm.cms.server.wechat.infrastructure.startup;

import cn.tripcrm.cms.server.wechat.application.job.WechatSyncDispatcher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 后台轮询只在非测试档开启；测试直接调用 dispatcher，避免真实等待与并发干扰。 */
@Component
@ConditionalOnProperty(name = "cms.wechat.polling-enabled", havingValue = "true", matchIfMissing = true)
public class WechatSyncPoller {

	private final WechatSyncDispatcher dispatcher;

	public WechatSyncPoller(WechatSyncDispatcher dispatcher) {
		this.dispatcher = dispatcher;
	}

	@Scheduled(fixedDelayString = "${cms.wechat.poll-interval-ms:10000}",
			initialDelayString = "${cms.wechat.poll-interval-ms:10000}")
	public void poll() {
		dispatcher.dispatchDue();
	}
}
