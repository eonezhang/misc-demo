package cn.tripcrm.cms.server.interfaces.rest.tag.dto;

/** 合并：expectedVersion 守卫源标签，targetTagId 指向要把引用转入的目标标签。 */
public record MergeTagRequest(Long expectedVersion, Long targetTagId) {
}
