package cn.tripcrm.cms.server.article.application.dto;

import java.time.Instant;
import java.util.List;

/**
 * 前台列表与首页模块共用的卡片读模型（spec §API 契约的固定字段集）。
 * 只有摘要，没有正文；SUBSCRIBED 文章与其他文章在这里没有任何差别，遮蔽只作用于详情。
 */
public record PublicArticleListItem(String slug, String title, String summary, String columnCode,
		List<TagView> tags, Instant publishedAt, long views, String accessPolicy, String coverMediaUrl) {

	public record TagView(Long id, String name) {
	}
}
