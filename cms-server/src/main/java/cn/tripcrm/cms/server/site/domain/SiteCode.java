package cn.tripcrm.cms.server.site.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

/** 站点标识值对象（非空、去首尾空白、不超过 64 字符）。 */
public record SiteCode(String value) {

	public static final int MAX_LENGTH = 64;

	public SiteCode {
		if (value == null || value.isBlank()) {
			throw BusinessException.invalidField(SiteErrorCode.INVALID_SITE_REQUEST,
					"siteCode", "SITE_CODE_REQUIRED");
		}
		String trimmed = value.strip();
		if (trimmed.length() > MAX_LENGTH) {
			throw BusinessException.invalidField(SiteErrorCode.INVALID_SITE_REQUEST,
					"siteCode", "SITE_CODE_TOO_LONG");
		}
		value = trimmed;
	}
}
