package cn.tripcrm.cms.server.wechat.application.dto;

import java.util.List;

public record WechatRemotePageView(List<WechatRemoteArticleView> items, long total, int page, int size,
		int totalPages) {
}
