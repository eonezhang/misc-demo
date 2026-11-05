package cn.tripcrm.cms.server.domain.site;

import java.util.List;

/** 出站端口：配置变更留痕。只有追加与读取，没有任何修改入口。 */
public interface SiteConfigChangeRepository {

	SiteConfigChange append(Long siteId, SiteConfigChange change);

	/** 最新在前的一页留痕（page 从 0 起）。 */
	List<SiteConfigChange> findPage(Long siteId, int page, int size);

	long count(Long siteId);
}
