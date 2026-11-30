package cn.tripcrm.cms.server.wechat.domain.repository;

import cn.tripcrm.cms.server.wechat.domain.WechatAccount;

import java.util.Optional;

/** 出站端口：站点公众号设置的持久化。 */
public interface WechatAccountRepository {

	Optional<WechatAccount> findBySiteId(Long siteId);

	WechatAccount create(WechatAccount account);

	/** 仅当库中版本仍等于 expectedVersion 时更新；否则抛版本冲突。 */
	WechatAccount update(WechatAccount account, long expectedVersion);

	WechatAccount updateVerification(WechatAccount account);
}
