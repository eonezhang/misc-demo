package cn.tripcrm.cms.server.wechat.application.dto;

/** 从本站媒体库读出的图片字节与上传微信所需的 MIME 类型。 */
public record WechatMediaBytes(byte[] bytes, String contentType) {

	public WechatMediaBytes {
		if (bytes == null || bytes.length == 0) {
			throw new IllegalArgumentException("media bytes must not be empty");
		}
	}

	@Override
	public byte[] bytes() {
		return bytes.clone();
	}
}
