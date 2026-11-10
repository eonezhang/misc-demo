package cn.tripcrm.cms.server.interfaces.rest.article.dto;

/** 提审请求体：携带 expectedVersion 与一句可选的提交说明。 */
public record SubmitArticleRequest(Long expectedVersion, String note) {
}
