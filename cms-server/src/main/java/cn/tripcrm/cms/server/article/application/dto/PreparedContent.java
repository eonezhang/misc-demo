package cn.tripcrm.cms.server.article.application.dto;

import cn.tripcrm.cms.server.article.domain.value.ArticleContent;

/** 写路径准备好的内容：Markdown/HTML 已渲染净化，可以入库。 */
public record PreparedContent(ArticleContent content) {
}
