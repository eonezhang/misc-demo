package cn.tripcrm.cms.server.domain.site;

import java.util.List;
import java.util.Optional;

/** 出站端口：站点的存放处。隔离与唯一性由仓储层强制（ADR-0001）。 */
public interface SiteRepository {

	Optional<Site> findByCode(String siteCode);

	List<Site> findAll();

	Site save(Site site);
}
