package cn.tripcrm.cms.server.staff.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.nio.charset.StandardCharsets;

/**
 * 密码策略：至少 12 位、含大小写与数字、不得与用户名相同。
 * BCrypt 只接受 72 字节以内的密码；超长必须在领域边界就变成字段级错误，
 * 否则编码器的 IllegalArgumentException 会漏成 500。
 */
public final class PasswordPolicy {

	public static final int MIN_LENGTH = 12;
	private static final int MAX_BCRYPT_BYTES = 72;

	public void check(String username, String rawPassword) {
		if (rawPassword == null || rawPassword.length() < MIN_LENGTH) {
			throw invalid("PASSWORD_TOO_SHORT");
		}
		if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
			throw invalid("PASSWORD_TOO_LONG");
		}
		if (rawPassword.codePoints().noneMatch(Character::isUpperCase)) {
			throw invalid("PASSWORD_MISSING_UPPERCASE");
		}
		if (rawPassword.codePoints().noneMatch(Character::isLowerCase)) {
			throw invalid("PASSWORD_MISSING_LOWERCASE");
		}
		if (rawPassword.codePoints().noneMatch(Character::isDigit)) {
			throw invalid("PASSWORD_MISSING_DIGIT");
		}
		if (rawPassword.equals(username)) {
			throw invalid("PASSWORD_EQUALS_USERNAME");
		}
	}

	private static BusinessException invalid(String reason) {
		return BusinessException.invalidField(StaffErrorCode.INVALID_STAFF_ACCOUNT, "password", reason);
	}
}
