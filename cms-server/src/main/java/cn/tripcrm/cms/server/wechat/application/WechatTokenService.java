package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.port.WechatTokenPort;

import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import org.springframework.stereotype.Service;

/** token 的集中入口：缓存未命中由端口单飞刷新，业务侧不接触密钥细节。 */
@Service
public class WechatTokenService {

	private final WechatTokenPort tokens;

	public WechatTokenService(WechatTokenPort tokens) {
		this.tokens = tokens;
	}

	public String token(WechatCredential credential) {
		return tokens.token(credential);
	}

	public String refresh(WechatCredential credential) {
		tokens.invalidate(credential);
		return tokens.token(credential);
	}
}
