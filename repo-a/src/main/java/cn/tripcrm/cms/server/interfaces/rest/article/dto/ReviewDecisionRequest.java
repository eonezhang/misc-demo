package cn.tripcrm.cms.server.interfaces.rest.article.dto;

/**
 * 审核请求体：expectedVersion + 结论 + 可选的打回理由（打回时必填由领域裁定）
 * + 可选的预约发布时间（ISO-8601 带偏移的瞬时；认可时生效，窗口校验在领域内）。
 */
public record ReviewDecisionRequest(Long expectedVersion, String decision, String reason, String publishAt) {
}
