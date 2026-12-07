package cn.tripcrm.cms.server.article.domain.value;

/** 一条已到期并被当前事务锁住的预约；站点与文章身份足以让调用方重新加载聚合。 */
public record DueScheduledPublication(Long siteId, Long articleId) {
}
