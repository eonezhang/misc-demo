package cn.tripcrm.cms.server.infrastructure.persistence.staff;

import cn.tripcrm.cms.server.domain.staff.PlatformRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StaffAccountJpaRepository extends JpaRepository<StaffAccountEntity, Long> {

	boolean existsByPlatformRole(PlatformRole platformRole);

	Optional<StaffAccountEntity> findByUsername(String username);

	/**
	 * 版本推进由库裁定：影响 0 行就是别人先改过，不先查再写，避免并发下两个请求都通过预检。
	 */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update StaffAccountEntity account
			   set account.passwordHash = :passwordHash,
			       account.enabled = :enabled,
			       account.version = account.version + 1,
			       account.lastModifiedBy = :actorId
			 where account.id = :id
		   and account.version = :expectedVersion
			""")
	int updateAccount(@Param("id") Long id, @Param("passwordHash") String passwordHash,
			@Param("enabled") boolean enabled, @Param("actorId") Long actorId,
			@Param("expectedVersion") long expectedVersion);
}
