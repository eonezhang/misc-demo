package cn.tripcrm.cms.server.wechat.application.support;

import cn.tripcrm.cms.server.site.application.SiteConfiguration;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import org.springframework.stereotype.Component;

/** 从站点公开配置取文章公开地址前缀；没有配置时留空，由适配层给出提示。 */
@Component
public class WechatPublicUrlProvider {

	private final SiteConfiguration configurations;

	public WechatPublicUrlProvider(SiteConfiguration configurations) {
		this.configurations = configurations;
	}

	public String baseUrl(Long siteId) {
		return configurations.find(siteId, SiteConfigKey.SITE_PUBLIC_BASE_URL)
				.filter(item -> item.value() instanceof SiteConfigValue.Text)
				.map(item -> ((SiteConfigValue.Text) item.value()).value())
				.orElse(null);
	}
}
