package cn.tripcrm.cms.server.wechat.infrastructure;

import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import cn.tripcrm.cms.server.wechat.application.port.WechatSitePort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class WechatSiteAdapter implements WechatSitePort {

	private final SiteRepository sites;

	public WechatSiteAdapter(SiteRepository sites) {
		this.sites = sites;
	}

	@Override
	public Optional<String> siteCode(Long siteId) {
		return sites.findAllByIds(java.util.List.of(siteId)).stream()
				.findFirst().map(Site::siteCode);
	}
}
