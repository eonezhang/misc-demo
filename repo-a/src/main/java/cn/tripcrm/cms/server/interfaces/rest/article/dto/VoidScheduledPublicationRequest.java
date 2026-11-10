package cn.tripcrm.cms.server.interfaces.rest.article.dto;

/** 作废预约的请求体：只需要携带当前版本，避免清掉别人刚推进的预约。 */
public record VoidScheduledPublicationRequest(Long expectedVersion) {
}
