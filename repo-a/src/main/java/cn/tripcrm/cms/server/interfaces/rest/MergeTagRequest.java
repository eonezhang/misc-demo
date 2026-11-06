package cn.tripcrm.cms.server.interfaces.rest;

/** 合并：expectedVersion 守卫源标签，targetTagId 指向要把引用转入的目标标签。 */
record MergeTagRequest(Long expectedVersion, Long targetTagId) {
}
