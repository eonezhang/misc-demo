package cn.tripcrm.cms.server.article.application.dto;

import java.util.List;

/** 审核队列一页读模型：每项都是送审内容的完整快照（含 Markdown 与渲染后的 HTML）。 */
public record ReviewQueueView(List<ArticleSnapshot> items, long total) {
}
