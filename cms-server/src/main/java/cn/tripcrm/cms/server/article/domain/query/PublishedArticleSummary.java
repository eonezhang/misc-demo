package cn.tripcrm.cms.server.article.domain.query;

import cn.tripcrm.cms.server.article.domain.value.AccessPolicy;
import java.time.Instant;

/**
 * 列表与首页模块共用的已上线文章摘要：只含卡片需要的字段，正文永远不在这里，
 * 因此列表不会因为订阅遮蔽而多一条分支。封面只给媒体 id，完整地址由读路径按站点前缀拼出。
 */
public record PublishedArticleSummary(Long articleId, String slug, String title, String summary,
		String columnCode, Instant publishedAt, long views, AccessPolicy accessPolicy, Long coverMediaId) {
}
