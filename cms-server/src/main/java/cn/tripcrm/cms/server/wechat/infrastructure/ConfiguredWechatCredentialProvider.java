package cn.tripcrm.cms.server.wechat.infrastructure;

import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import cn.tripcrm.cms.server.wechat.application.port.WechatCredentialPort;
import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** 凭证按 siteCode 从部署配置解析；数据库与后台 API 永远拿不到 appSecret。 */
@Component
public class ConfiguredWechatCredentialProvider implements WechatCredentialPort {

	private final WechatProperties properties;
	private final SiteRepository sites;

	public ConfiguredWechatCredentialProvider(WechatProperties properties, SiteRepository sites) {
		this.properties = properties;
		this.sites = sites;
	}

	@Override
	public Optional<WechatCredential> find(Long siteId) {
		for (var entry : properties.accounts().entrySet()) {
			Optional<Site> site = sites.findByCode(entry.getKey());
			if (site.isPresent() && site.get().id().equals(siteId)) {
				WechatProperties.Account account = entry.getValue();
				return Optional.of(new WechatCredential(account.appId(), account.appSecret()));
			}
		}
		return Optional.empty();
	}
}
