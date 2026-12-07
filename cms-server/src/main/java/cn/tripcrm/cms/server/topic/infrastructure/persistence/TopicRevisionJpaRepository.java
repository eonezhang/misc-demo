package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TopicRevisionJpaRepository extends JpaRepository<TopicRevisionEntity, Long> {
	Optional<TopicRevisionEntity> findBySiteIdAndTopicIdAndActiveTrue(Long siteId, Long topicId);
	Optional<TopicRevisionEntity> findFirstBySiteIdAndTopicIdOrderByIdDesc(Long siteId, Long topicId);
	@Modifying(clearAutomatically=true,flushAutomatically=true)
	@Query("update TopicRevisionEntity r set r.active=false where r.siteId=:siteId and r.topicId=:topicId and r.active=true")
	int deactivate(@Param("siteId") Long siteId,@Param("topicId") Long topicId);
	@Query(value="select r.id from topic_revision r join topic t on t.id=r.topic_id and t.deleted_at is null"
			+ " where r.review_state='APPROVED' and r.active=true and r.publish_at<=:now"
			+ " order by r.publish_at for update of r skip locked limit :limit",nativeQuery=true)
	List<Long> findDue(@Param("now") Instant now,@Param("limit") int limit);
	@Query(value="select id from topic_revision where site_id=:siteId and topic_id=:topicId and review_state='APPROVED' and active=true and publish_at<=:now for update",nativeQuery=true)
	List<Long> findScheduledForUpdate(@Param("siteId") Long siteId,@Param("topicId") Long topicId,@Param("now") Instant now);
}
