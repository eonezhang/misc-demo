package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.topic.domain.TopicRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** 单轮批量认领，逐专题委托给独立事务；单个失败只记录并在下轮重试。 */
@Service
public class TopicPublicationScheduler {
	private static final Logger LOGGER = LoggerFactory.getLogger(TopicPublicationScheduler.class);
	private final TopicScheduledPublicationClaimant claimant;
	private final TopicScheduledPublicationWorker worker;

	public TopicPublicationScheduler(TopicScheduledPublicationClaimant claimant,
			TopicScheduledPublicationWorker worker) {
		this.claimant = claimant;
		this.worker = worker;
	}

	public int publishDue(Instant now) {
		int completed = 0;
		for (TopicRepository.DueTopic due : claimant.claimDue(now, 20)) {
			try {
				if (worker.publishDue(due.topicId(), due.siteId(), now)) completed++;
			}
			catch (RuntimeException failure) {
				LOGGER.warn("Scheduled publication failed for topic {} in site {}; it remains due for retry",
						due.topicId(), due.siteId(), failure);
			}
		}
		return completed;
	}
}
