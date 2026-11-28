package cn.tripcrm.cms.server.staff.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

/**
 * 登录用户名的规范化结果：去首尾空白、非空、不超过列的宽度。
 * 建号与登录必须用同一个口径，否则唯一性判断会漂移。
 */
public record StaffUsername(String value) {

	public static final int MAX_LENGTH = 64;

	public static StaffUsername of(String raw) {
		if (raw == null || raw.isBlank()) {
			throw BusinessException.invalidField(StaffErrorCode.INVALID_STAFF_ACCOUNT,
					"username", "USERNAME_REQUIRED");
		}
		String trimmed = raw.trim();
		if (trimmed.length() > MAX_LENGTH) {
			throw BusinessException.invalidField(StaffErrorCode.INVALID_STAFF_ACCOUNT,
					"username", "USERNAME_TOO_LONG");
		}
		return new StaffUsername(trimmed);
	}
}
