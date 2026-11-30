package cn.tripcrm.cms.server.wechat.application.port;

import cn.tripcrm.cms.server.wechat.domain.value.WechatAdaptedContent;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;

/** 出站端口：把 CMS 正文适配为公众号正文，纯本地转换，不访问网络。 */
public interface WechatContentAdapterPort {

	WechatAdaptedContent adapt(WechatArticleSource source, String author, String baseUrl);
}
