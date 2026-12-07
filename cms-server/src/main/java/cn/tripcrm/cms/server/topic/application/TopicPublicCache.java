package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.topic.domain.PublishedTopicVersion;
import java.util.function.Supplier;

/** 冻结专题文档缓存；公开文章卡与媒体地址不属于缓存值。 */
public interface TopicPublicCache {
	PublishedTopicVersion read(Long siteId, String slug, Supplier<PublishedTopicVersion> loader);
	void invalidate(Long siteId, String slug);
}
