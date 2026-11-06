package cn.tripcrm.cms.server.interfaces.rest;

/** 提审请求体：携带 expectedVersion 与一句可选的提交说明。 */
record SubmitArticleRequest(Long expectedVersion, String note) {
}
