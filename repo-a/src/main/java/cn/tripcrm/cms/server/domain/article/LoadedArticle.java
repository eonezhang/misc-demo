package cn.tripcrm.cms.server.domain.article;

/** 文章与它唯一的那份 Revision 一起读出、一起写入：不存在只有文章没有内容的中间态。 */
public record LoadedArticle(Article article, Revision revision) {
}
