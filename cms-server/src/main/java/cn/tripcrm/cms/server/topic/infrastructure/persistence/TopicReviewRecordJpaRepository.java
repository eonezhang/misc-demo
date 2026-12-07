package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TopicReviewRecordJpaRepository extends JpaRepository<TopicReviewRecordEntity, Long> {
	List<TopicReviewRecordEntity> findBySiteIdAndTopicIdOrderByCreatedAtAsc(Long siteId,Long topicId);
}
