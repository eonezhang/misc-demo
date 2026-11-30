package cn.tripcrm.cms.server.wechat.application.port;

import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;

import java.util.Optional;

/** 出站端口：凭证只从部署配置解析，后台 API 永远读不到密钥。 */
public interface WechatCredentialPort {

	Optional<WechatCredential> find(Long siteId);
}
