package cn.tripcrm.cms.server.site.application;

import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;

import java.time.Instant;

/** 留痕的读模型：把操作人 id 换成可展示的用户名，其余字段照搬留痕本身。 */
public record SiteConfigChangeView(SiteConfigKey key, SiteConfigValue oldValue, SiteConfigValue newValue,
		String changedBy, Instant changedAt) {
}
