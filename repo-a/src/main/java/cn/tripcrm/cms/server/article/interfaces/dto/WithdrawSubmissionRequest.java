package cn.tripcrm.cms.server.article.interfaces.dto;

/** 撤回提交请求体：只带 expectedVersion，撤回不写理由。 */
public record WithdrawSubmissionRequest(Long expectedVersion) {
}
