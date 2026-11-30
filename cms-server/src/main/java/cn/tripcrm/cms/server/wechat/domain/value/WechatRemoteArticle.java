package cn.tripcrm.cms.server.wechat.domain.value;

import java.time.Instant;

/** 远程文章详情；contentHtml 是微信原始正文，只允许在导入链路内部使用，绝不直接回给浏览器。 */
public record WechatRemoteArticle(WechatRemoteSource source, String sourceId, String title, String author,
		String digest, String contentHtml, String contentSourceUrl, String coverUrl, Instant updatedAt,
		String remoteUrl) {
}
