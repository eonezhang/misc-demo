package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.topic.domain.TopicContent;

/** 预览沿用已授权站点，避免管理请求依赖只存在于公开过滤器的站点上下文。 */
public record TopicPreview(Site site, long topicId, String slug, TopicContent content) {}
