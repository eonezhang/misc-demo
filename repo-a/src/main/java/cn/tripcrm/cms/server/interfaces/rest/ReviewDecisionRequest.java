package cn.tripcrm.cms.server.interfaces.rest;

/** 审核请求体：expectedVersion + 结论 + 可选的打回理由（打回时必填由领域裁定）。 */
record ReviewDecisionRequest(Long expectedVersion, String decision, String reason) {
}
