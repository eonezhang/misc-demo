package cn.tripcrm.cms.server.media.domain;

import java.util.Locale;
import java.util.Optional;

/**
 * 上传白名单里的媒体格式（工单 07）。每个格式自己持有：扩展名、粗粒度类别、
 * 以及音视频文件头的签名规则——判定逻辑跟着类型走，不散在控制器或适配器里。
 *
 * <p>图片以"能否被解码"为唯一判定（由 ThumbnailGenerator 经 ImageIO 完成），
 * 因此这里不为图片定义文件头签名。
 */
public enum MediaType {

	JPG("jpg", MediaCategory.IMAGE),
	PNG("png", MediaCategory.IMAGE),
	GIF("gif", MediaCategory.IMAGE),
	WEBP("webp", MediaCategory.IMAGE),
	MP3("mp3", MediaCategory.AUDIO),
	WAV("wav", MediaCategory.AUDIO),
	MP4("mp4", MediaCategory.VIDEO);

	private final String extension;
	private final MediaCategory category;

	MediaType(String extension, MediaCategory category) {
		this.extension = extension;
		this.category = category;
	}

	public String extension() {
		return extension;
	}

	public MediaCategory category() {
		return category;
	}

	public boolean isImage() {
		return category == MediaCategory.IMAGE;
	}

	/** 从原始文件名的扩展名解析类型；大小写不敏感，未知扩展名返回空。 */
	public static Optional<MediaType> byExtension(String extension) {
		if (extension == null) {
			return Optional.empty();
		}
		String normalized = extension.toLowerCase(Locale.ROOT);
		for (MediaType type : values()) {
			if (type.extension.equals(normalized)) {
				return Optional.of(type);
			}
		}
		return Optional.empty();
	}

	/** 列表筛选用的解析：接受格式名（jpg）或枚举名（JPG），不接受类别名（类别在控制器展开）。 */
	public static Optional<MediaType> byCode(String code) {
		if (code == null) {
			return Optional.empty();
		}
		String normalized = code.toLowerCase(Locale.ROOT);
		for (MediaType type : values()) {
			if (type.extension.equals(normalized) || type.name().toLowerCase(Locale.ROOT).equals(normalized)) {
				return Optional.of(type);
			}
		}
		return Optional.empty();
	}

	/**
	 * 手写文件头签名核验（不引入新库）：把文本/HTML 改扩展名冒充音视频的上传在这里被拒。
	 * 图片不走这里——它们由解码判定。header 至少取 12 字节。
	 */
	public boolean matchesSignature(byte[] header) {
		if (header == null) {
			return false;
		}
		return switch (this) {
			case WAV -> hasAscii(header, 0, "RIFF") && hasAscii(header, 8, "WAVE");
			case MP3 -> hasAscii(header, 0, "ID3") || frameSync(header);
			// 合法 MP4 的首个 box 可能是 free/wide 等填充，ftyp 不一定在偏移 4。
			case MP4 -> containsAscii(header, "ftyp");
			default -> true; // 图片以解码判定，不依赖文件头
		};
	}

	private static boolean frameSync(byte[] header) {
		return header.length >= 2
				&& (header[0] & 0xFF) == 0xFF
				&& (header[1] & 0xE0) == 0xE0;
	}

	private static boolean containsAscii(byte[] header, String token) {
		for (int offset = 0; offset + token.length() <= header.length; offset++) {
			if (hasAscii(header, offset, token)) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasAscii(byte[] header, int offset, String token) {
		if (header.length < offset + token.length()) {
			return false;
		}
		for (int i = 0; i < token.length(); i++) {
			if (header[offset + i] != (byte) token.charAt(i)) {
				return false;
			}
		}
		return true;
	}
}
