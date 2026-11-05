package cn.tripcrm.cms.server.domain.site;

import java.util.List;
import java.util.Optional;

/**
 * 出站端口：站点配置项。写入带期望版本，落库时由条件更新或唯一约束裁定并发，
 * 冲突翻译成 {@link SiteConfigVersionConflictException}，绝不让并发写变成 500。
 */
public interface SiteConfigRepository {

	Optional<SiteConfigItem> find(Long siteId, SiteConfigKey key);

	List<SiteConfigItem> findAll(Long siteId);

	/** 首次写入；同键已被并发创建时抛出版本冲突。 */
	SiteConfigItem insert(Long siteId, SiteConfigItem item);

	/** 仅当库里版本仍是 expectedVersion 时推进；否则抛出版本冲突。 */
	void revise(Long siteId, SiteConfigItem revised, long expectedVersion);
}
