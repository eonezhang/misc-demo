package cn.tripcrm.cms.server.wechat.domain.value;

import java.util.List;

/** 远程分页结果；total 来自微信 batchget 的 total_count。 */
public record WechatRemotePage(List<WechatRemoteArticleSummary> items, long total, int page, int size) {

	public WechatRemotePage {
		items = List.copyOf(items);
	}

	public int totalPages() {
		return (int) ((total + size - 1) / size);
	}
}
