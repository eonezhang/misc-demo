package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;

public interface TopicJpaRepository extends JpaRepository<TopicEntity, Long> {
	Optional<TopicEntity> findBySiteIdAndIdAndDeletedAtIsNull(Long siteId, Long id);
	@Modifying(clearAutomatically=true, flushAutomatically=true) @Query("""
		update TopicEntity t set t.slug=:slug,t.publicationState=:state,t.publishedAt=:publishedAt,
		t.version=:version,t.updatedBy=:actorId,t.updatedAt=:now
		where t.siteId=:siteId and t.id=:id and t.version=:expected and t.deletedAt is null""")
	int update(@Param("siteId") Long siteId,@Param("id") Long id,@Param("slug") String slug,
		@Param("state") String state,@Param("publishedAt") Instant publishedAt,@Param("version") long version,
		@Param("actorId") long actorId,@Param("now") Instant now,@Param("expected") long expected);
	@Modifying(clearAutomatically=true, flushAutomatically=true) @Query("""
		update TopicEntity t set t.deletedAt=:now,t.updatedAt=:now,t.updatedBy=:actorId,t.version=:version
		where t.siteId=:siteId and t.id=:id and t.version=:expected and t.deletedAt is null""")
	int delete(@Param("siteId") Long siteId,@Param("id") Long id,@Param("version") long version,
		@Param("actorId") long actorId,@Param("now") Instant now,@Param("expected") long expected);
}
