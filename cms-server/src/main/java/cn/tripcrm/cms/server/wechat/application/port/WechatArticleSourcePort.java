package cn.tripcrm.cms.server.wechat.application.port;

import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;

import java.util.Optional;

/** 出站端口：读取已上线的文章内容，跨 feature 只经端口，不碰文章模块的持久化内部。 */
public interface WechatArticleSourcePort {

	Optional<WechatArticleSource> findPublished(Long siteId, long articleId);
}
