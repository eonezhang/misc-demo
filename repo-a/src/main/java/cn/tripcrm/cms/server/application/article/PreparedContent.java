package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.ArticleContent;

import java.util.List;

/** 写路径准备好的内容：Markdown/HTML 已渲染净化，媒体警告已算好，可以入库。 */
public record PreparedContent(ArticleContent content, List<ArticleSnapshot.Warning> warnings) {
}
