package cn.tripcrm.cms.server.wechat.application.dto;

import java.util.List;

/** 任务分页视图，与 common.PageResponse 的形状对应。 */
public record WechatJobPageView(List<WechatJobView> items, long total, int page, int size, int totalPages) {
}
