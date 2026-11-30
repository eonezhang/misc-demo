package cn.tripcrm.cms.server.wechat.application.port;

import cn.tripcrm.cms.server.wechat.application.dto.WechatHttpRequest;
import cn.tripcrm.cms.server.wechat.application.dto.WechatHttpResponse;
import cn.tripcrm.cms.server.wechat.application.error.WechatTransportException;

import java.net.URI;

/** 出站端口：具备字节体与超时的 HTTP 客户端，由基础设施用 JDK HttpClient 实现。 */
public interface WechatHttpClientPort {

	WechatHttpResponse execute(WechatHttpRequest request) throws WechatTransportException;

	/** 下载二进制资源（导入微信图床图片）；非 2xx 视为传输失败。 */
	byte[] download(URI uri) throws WechatTransportException;
}
