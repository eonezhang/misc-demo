package cn.tripcrm.cms.server.wechat.domain.value;

/**
 * 正文里的一张待上传图片。placeholder 是适配后的 HTML 中唯一对应的令牌，
 * 上传成功后按令牌原地替换，避免用图片内容或文件名做匹配。
 */
public record WechatImageRef(long mediaId, String placeholder, byte[] bytes, String contentType,
		long sizeBytes) {

	public WechatImageRef {
		if (bytes == null || bytes.length == 0) {
			throw new IllegalArgumentException("wechat image bytes must not be empty");
		}
	}

	@Override
	public byte[] bytes() {
		return bytes.clone();
	}
}
