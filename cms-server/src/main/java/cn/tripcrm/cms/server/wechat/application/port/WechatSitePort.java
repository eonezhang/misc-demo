package cn.tripcrm.cms.server.wechat.application.port;

import java.util.Optional;

/** 出站端口：后台任务只有 siteId，需要站点编码才能调用媒体与文章应用服务。 */
public interface WechatSitePort {

	Optional<String> siteCode(Long siteId);
}
