package cn.tripcrm.cms.server.homepage.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface HomepageLayoutJpaRepository extends JpaRepository<HomepageLayoutEntity, Long> {

	Optional<HomepageLayoutEntity> findBySiteId(Long siteId);

	/** 条件更新是乐观锁的落点：版本不是调用方看到的那一版时影响 0 行，由适配器翻成冲突。 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update HomepageLayoutEntity layout
			   set layout.layoutJson = :layoutJson,
			       layout.version = :newVersion,
			       layout.updatedBy = :updatedBy,
			       layout.updatedAt = :updatedAt
			 where layout.siteId = :siteId
			   and layout.version = :expectedVersion
			""")
	int revise(@Param("siteId") Long siteId, @Param("layoutJson") String layoutJson,
			@Param("newVersion") long newVersion, @Param("updatedBy") long updatedBy,
			@Param("updatedAt") Instant updatedAt, @Param("expectedVersion") long expectedVersion);
}
