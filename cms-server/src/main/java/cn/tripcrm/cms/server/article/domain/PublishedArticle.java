package cn.tripcrm.cms.server.article.domain;

import cn.tripcrm.cms.server.article.domain.Article;

/** 前台读取需要的一对：线上事实（{@link Article}）与当前生效内容（{@link PublishedVersion}）。 */
public record PublishedArticle(Article article, PublishedVersion version) {
}
