package cn.tripcrm.cms.server.media.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

/** 原始上传文件名值对象（非空、去首尾空白、不超过 512 字符），并负责提取扩展名解析 {@link MediaType}。 */
public record OriginalFilename(String value) {

	public static final int MAX_LENGTH = 512;

	public OriginalFilename {
		if (value == null || value.isBlank()) {
			throw BusinessException.invalidField(MediaErrorCode.INVALID_MEDIA_REQUEST,
					"file", "INVALID_FILENAME");
		}
		String trimmed = value.strip();
		if (trimmed.length() > MAX_LENGTH) {
			throw BusinessException.invalidField(MediaErrorCode.INVALID_MEDIA_REQUEST,
					"file", "INVALID_FILENAME");
		}
		value = trimmed;
	}

	public MediaType resolveMediaType() {
		int dot = value.lastIndexOf('.');
		String extension = (dot < 0 || dot == value.length() - 1) ? "" : value.substring(dot + 1);
		return MediaType.byExtension(extension)
				.orElseThrow(() -> new BusinessException(MediaErrorCode.MEDIA_TYPE_NOT_ALLOWED,
						"EXTENSION_NOT_ALLOWED", extension.isEmpty() ? null : extension));
	}
}
