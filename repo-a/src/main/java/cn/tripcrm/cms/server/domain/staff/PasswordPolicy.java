package cn.tripcrm.cms.server.domain.staff;

/**
 * 密码策略：至少 12 位、含大小写与数字、不得与用户名相同。
 * 只返回机器可读的规则码，由 HTTP 层放进字段级错误。
 */
public final class PasswordPolicy {

	public static final int MIN_LENGTH = 12;

	public void check(String username, String rawPassword) {
		if (rawPassword == null || rawPassword.length() < MIN_LENGTH) {
			throw new InvalidStaffAccountDataException("password", "PASSWORD_TOO_SHORT");
		}
		if (rawPassword.codePoints().noneMatch(Character::isUpperCase)) {
			throw new InvalidStaffAccountDataException("password", "PASSWORD_MISSING_UPPERCASE");
		}
		if (rawPassword.codePoints().noneMatch(Character::isLowerCase)) {
			throw new InvalidStaffAccountDataException("password", "PASSWORD_MISSING_LOWERCASE");
		}
		if (rawPassword.codePoints().noneMatch(Character::isDigit)) {
			throw new InvalidStaffAccountDataException("password", "PASSWORD_MISSING_DIGIT");
		}
		if (rawPassword.equals(username)) {
			throw new InvalidStaffAccountDataException("password", "PASSWORD_EQUALS_USERNAME");
		}
	}
}
