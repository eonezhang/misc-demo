package cn.tripcrm.cms.server.site.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

/** 站点显示名称值对象（非空、去首尾空白、不超过 200 字符）。 */
public record SiteName(String value) {

	public static final int MAX_LENGTH = 200;

	public SiteName {
		if (value == null || value.isBlank()) {
			throw BusinessException.invalidField(SiteErrorCode.INVALID_SITE_REQUEST, "name", "NAME_REQUIRED");
		}
		String trimmed = value.strip();
		if (trimmed.length() > MAX_LENGTH) {
			throw BusinessException.invalidField(SiteErrorCode.INVALID_SITE_REQUEST, "name", "NAME_TOO_LONG");
		}
		value = trimmed;
	}
}
