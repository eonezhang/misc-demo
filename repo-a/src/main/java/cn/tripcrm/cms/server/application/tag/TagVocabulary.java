package cn.tripcrm.cms.server.application.tag;

import java.util.List;

/**
 * 标签词表的读模型：含停用标签（供 ADMIN 治理），每项带引用数；
 * 并带上本站每篇标签数上限的有效值（读自站点配置，缺省 10），供前台选标签时判定上限。
 */
public record TagVocabulary(List<TagSnapshot> items, int maxTagsPerArticle) {
}
