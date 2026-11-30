package cn.tripcrm.cms.server.wechat.domain.query;

import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;

import java.util.List;

/** 任务分页读模型（仓储 outbound port 的返回类型，不依赖 Spring Data）。 */
public record WechatJobPage(List<WechatSyncJob> items, long total, int page, int size) {

	public WechatJobPage {
		items = List.copyOf(items);
	}

	public int totalPages() {
		return (int) ((total + size - 1) / size);
	}
}
