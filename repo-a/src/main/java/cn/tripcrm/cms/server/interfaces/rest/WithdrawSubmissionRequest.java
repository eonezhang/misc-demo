package cn.tripcrm.cms.server.interfaces.rest;

/** 撤回提交请求体：只带 expectedVersion，撤回不写理由。 */
record WithdrawSubmissionRequest(Long expectedVersion) {
}
