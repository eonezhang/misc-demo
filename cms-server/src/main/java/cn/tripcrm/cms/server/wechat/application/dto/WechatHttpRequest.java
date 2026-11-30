package cn.tripcrm.cms.server.wechat.application.dto;

import java.net.URI;
import java.util.Map;

/** 公众号 HTTP 出站请求；body 是字节，支持 multipart 上传。 */
public record WechatHttpRequest(String method, URI uri, Map<String, String> headers, byte[] body) {

	public WechatHttpRequest {
		headers = Map.copyOf(headers);
		body = body == null ? new byte[0] : body.clone();
	}

	@Override
	public byte[] body() {
		return body.clone();
	}

	public static WechatHttpRequest post(URI uri, Map<String, String> headers, byte[] body) {
		return new WechatHttpRequest("POST", uri, headers, body);
	}

	public static WechatHttpRequest get(URI uri, Map<String, String> headers) {
		return new WechatHttpRequest("GET", uri, headers, null);
	}
}
