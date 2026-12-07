package cn.tripcrm.cms.server.topic.infrastructure.startup;

import cn.tripcrm.cms.server.topic.application.TopicPublicationScheduler;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Clock;
import java.time.Instant;

@Component
@ConditionalOnProperty(name="cms.publication.polling-enabled",havingValue="true",matchIfMissing=true)
public class TopicScheduledPublicationPoller {
	private final TopicPublicationScheduler scheduler; private final Clock clock;
	public TopicScheduledPublicationPoller(TopicPublicationScheduler scheduler,Clock clock) { this.scheduler=scheduler;this.clock=clock; }
	@Scheduled(fixedDelayString="PT30S") public void poll() { scheduler.publishDue(Instant.now(clock)); }
}
