package cn.tripcrm.cms.server.wechat.application.port;

import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;

/** 出站端口：跨实例共享的 access_token 缓存与单飞刷新。 */
public interface WechatTokenPort {

	String token(WechatCredential credential);

	void invalidate(WechatCredential credential);
}
