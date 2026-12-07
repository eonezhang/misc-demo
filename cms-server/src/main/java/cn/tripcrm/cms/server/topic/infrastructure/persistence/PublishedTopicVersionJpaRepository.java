package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;

public interface PublishedTopicVersionJpaRepository extends JpaRepository<PublishedTopicVersionEntity, Long> {
	Optional<PublishedTopicVersionEntity> findBySiteIdAndTopicIdAndSupersededAtIsNull(Long siteId,Long topicId);
	@Query("select p from PublishedTopicVersionEntity p where p.siteId=:siteId and p.supersededAt is null and p.topicId=(select t.id from TopicEntity t where t.siteId=:siteId and t.slug=:slug and t.deletedAt is null and t.publicationState='PUBLISHED')")
	Optional<PublishedTopicVersionEntity> findPublic(@Param("siteId") Long siteId,@Param("slug") String slug);
	@Modifying(clearAutomatically=true,flushAutomatically=true)
	@Query("update PublishedTopicVersionEntity p set p.supersededAt=:now where p.siteId=:siteId and p.topicId=:topicId and p.supersededAt is null")
	int supersede(@Param("siteId") Long siteId,@Param("topicId") Long topicId,@Param("now") Instant now);

	/** 两份清理使用同一保留判据：当前版本之外，只保留最新一份历史快照。 */
	@Modifying(clearAutomatically=true,flushAutomatically=true)
	@Query(value="""
			delete from topic_media_reference
			 where owner_type='PUBLISHED_VERSION'
			   and owner_id in (select p.id from published_topic_version p
			                     where p.topic_id=:topicId
			                       and p.superseded_at is not null
			                       and p.id<>(select keep.id from published_topic_version keep
			                                   where keep.topic_id=:topicId
			                                     and keep.superseded_at is not null
			                                   order by keep.published_at desc,keep.id desc limit 1))
			""",nativeQuery=true)
	int pruneHistoryMediaReferences(@Param("topicId") Long topicId);

	@Modifying(clearAutomatically=true,flushAutomatically=true)
	@Query(value="""
			delete from published_topic_version
			 where topic_id=:topicId
			   and superseded_at is not null
			   and id<>(select keep.id from published_topic_version keep
			             where keep.topic_id=:topicId
			               and keep.superseded_at is not null
			             order by keep.published_at desc,keep.id desc limit 1)
			""",nativeQuery=true)
	int pruneHistory(@Param("topicId") Long topicId);
}
