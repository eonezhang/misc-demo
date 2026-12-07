package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.topic.domain.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** 短事务认领到期 ID；提交后释放行锁，再由逐专题事务复核并发布。 */
@Service
public class TopicScheduledPublicationClaimant {
	private final TopicRepository repository;

	public TopicScheduledPublicationClaimant(TopicRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public List<TopicRepository.DueTopic> claimDue(Instant now, int limit) {
		return repository.findDueIds(now, limit);
	}
}
