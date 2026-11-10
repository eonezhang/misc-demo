package cn.tripcrm.cms.server.infrastructure.persistence.site;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SiteConfigItemJpaRepository extends JpaRepository<SiteConfigItemEntity, Long> {

	Optional<SiteConfigItemEntity> findBySiteIdAndConfigKey(Long siteId, String configKey);

	List<SiteConfigItemEntity> findAllBySiteIdOrderByConfigKeyAsc(Long siteId);

	/**
	 * 首次写入用"存在即不写"而不是"先查再插"：两个并发首写只有一个能插入，
	 * 另一个拿到 0 行并回 409，不会把唯一约束冲突漏成 500。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query(value = """
			insert into site_config_item (site_id, config_key, value_json, version, updated_by, updated_at)
			values (:siteId, :configKey, :valueJson, :version, :updatedBy, :updatedAt)
			on conflict (site_id, config_key) do nothing
			""", nativeQuery = true)
	int insertIfAbsent(@Param("siteId") Long siteId, @Param("configKey") String configKey,
			@Param("valueJson") String valueJson, @Param("version") long version,
			@Param("updatedBy") long updatedBy, @Param("updatedAt") Instant updatedAt);

	/**
	 * 条件更新就是乐观锁的落点：版本不是调用方看到的那一版时影响 0 行，
	 * 由适配器翻译成 409，而不是覆盖别人刚写好的值。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update SiteConfigItemEntity item
			   set item.valueJson = :valueJson,
			       item.version = :newVersion,
			       item.updatedBy = :updatedBy,
			       item.updatedAt = :updatedAt
			 where item.siteId = :siteId
			   and item.configKey = :configKey
			   and item.version = :expectedVersion
			""")
	int revise(@Param("siteId") Long siteId, @Param("configKey") String configKey,
			@Param("valueJson") String valueJson, @Param("newVersion") long newVersion,
			@Param("updatedBy") long updatedBy, @Param("updatedAt") Instant updatedAt,
			@Param("expectedVersion") long expectedVersion);
}
