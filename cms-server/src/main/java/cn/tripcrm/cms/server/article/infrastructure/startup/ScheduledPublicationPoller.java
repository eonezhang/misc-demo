package cn.tripcrm.cms.server.article.infrastructure.startup;

import cn.tripcrm.cms.server.article.application.write.ScheduledPublicationPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 每 30 秒一轮的数据库轮询入口（ADR-0006）。生产默认开启；测试通过属性关闭后台任务，
 * 再直接调用 {@link ScheduledPublicationPublisher#publishDue()}，避免真实等待与并发干扰。
 */
@Component
@ConditionalOnProperty(name = "cms.publication.polling-enabled", havingValue = "true", matchIfMissing = true)
public class ScheduledPublicationPoller {

	private final ScheduledPublicationPublisher publisher;

	public ScheduledPublicationPoller(ScheduledPublicationPublisher publisher) {
		this.publisher = publisher;
	}

	@Scheduled(fixedDelayString = "${cms.publication.poll-interval-ms:30000}",
			initialDelayString = "${cms.publication.poll-interval-ms:30000}")
	public void poll() {
		publisher.publishDue();
	}
}
