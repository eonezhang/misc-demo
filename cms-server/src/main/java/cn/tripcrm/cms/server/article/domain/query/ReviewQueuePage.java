package cn.tripcrm.cms.server.article.domain.query;

import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import java.util.List;

/** 审核队列的一页：当前页的完整 Revision 与其文章，以及匹配总数。 */
public record ReviewQueuePage(List<LoadedArticle> items, long total) {
}
