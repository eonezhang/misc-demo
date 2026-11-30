package cn.tripcrm.cms.server.wechat.domain.value;

import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;

/** CMS 文章与公众号内容的关联状态，由 {@link WechatArticleLink#state()} 推导，不单独存列。 */
public enum WechatLinkState {

	NOT_SYNCED, DRAFT_SYNCED, PUBLISHING, PUBLISHED, FAILED, REMOTE_DELETED
}
