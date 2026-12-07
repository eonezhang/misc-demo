package cn.tripcrm.cms.server.article.domain.port;

/**
 * 出站端口：当前访问者是否对一篇 SUBSCRIBED 内容拥有订阅权利。
 * 本期没有读者身份与订阅关系，因此实现恒返回"无权利"；遮蔽判断在应用层，
 * 但"什么算有权利"是领域规则，所以端口放在 domain。
 */
public interface SubscriptionPolicy {

	boolean grantsSubscribedBody(Long siteId, Long articleId);
}
