package cn.tripcrm.cms.server.column.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.util.regex.Pattern;

/** 栏目标识值对象（4-80 字符、小写字母数字与连字符，可安全进入前台 URL）。 */
public record ColumnCode(String value) {

	public static final int MIN_LENGTH = 4;
	public static final int MAX_LENGTH = 80;
	public static final String REGEX = "^[a-z0-9]+(?:-[a-z0-9]+)*$";
	private static final Pattern PATTERN = Pattern.compile(REGEX);

	public ColumnCode {
		if (value == null || value.isBlank()) {
			throw BusinessException.invalidField(ColumnErrorCode.INVALID_COLUMN_REQUEST, "code", "CODE_REQUIRED");
		}
		String trimmed = value.strip();
		if (trimmed.length() < MIN_LENGTH || trimmed.length() > MAX_LENGTH
				|| !PATTERN.matcher(trimmed).matches()) {
			throw BusinessException.invalidField(ColumnErrorCode.INVALID_COLUMN_REQUEST,
					"code", "CODE_INVALID_FORMAT");
		}
		value = trimmed;
	}
}
