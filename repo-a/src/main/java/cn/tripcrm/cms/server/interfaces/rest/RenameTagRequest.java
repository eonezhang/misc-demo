package cn.tripcrm.cms.server.interfaces.rest;

/** 改名：expectedVersion 必填，name 规则由领域裁定。 */
record RenameTagRequest(Long expectedVersion, String name) {
}
