package cn.tripcrm.cms.server.article.infrastructure.subscription;

import cn.tripcrm.cms.server.article.domain.port.SubscriptionPolicy;
import org.springframework.stereotype.Component;

/**
 * 本期的订阅判定：没有读者身份、没有订阅关系，因此恒返回"无权利"。
 * SUBSCRIBED 内容对所有 Visitor 永久只露摘要，直到将来替换这个适配器（spec §Out of Scope）。
 */
@Component
public class NoSubscriptionAccessPolicy implements SubscriptionPolicy {

	@Override
	public boolean grantsSubscribedBody(Long siteId, Long articleId) {
		return false;
	}
}
