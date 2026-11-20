package cn.tripcrm.cms.server.tag.application;

/** resolve-or-create 的结果：created 区分"新建"与"复用既有标签"，HTTP 层据此回 201/200。 */
public record TagCreationResult(TagSnapshot tag, boolean created) {
}
