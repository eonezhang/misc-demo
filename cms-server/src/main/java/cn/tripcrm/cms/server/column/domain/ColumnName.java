package cn.tripcrm.cms.server.column.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

/** 栏目名称值对象（非空、去首尾空白、不超过 50 字符）。 */
public record ColumnName(String value) {

	public static final int MAX_LENGTH = 50;

	public ColumnName {
		if (value == null || value.isBlank()) {
			throw BusinessException.invalidField(ColumnErrorCode.INVALID_COLUMN_REQUEST, "name", "NAME_REQUIRED");
		}
		String trimmed = value.strip();
		if (trimmed.length() > MAX_LENGTH) {
			throw BusinessException.invalidField(ColumnErrorCode.INVALID_COLUMN_REQUEST, "name", "NAME_TOO_LONG");
		}
		value = trimmed;
	}
}
