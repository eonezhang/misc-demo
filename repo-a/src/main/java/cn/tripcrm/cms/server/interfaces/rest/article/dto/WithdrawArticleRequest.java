package cn.tripcrm.cms.server.interfaces.rest.article.dto;

/** 撤回请求体：expectedVersion + 必填理由（理由为空由领域拒绝，落在审核留痕里）。 */
public record WithdrawArticleRequest(Long expectedVersion, String reason) {
}
