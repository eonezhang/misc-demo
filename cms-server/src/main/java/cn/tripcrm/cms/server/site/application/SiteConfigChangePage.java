package cn.tripcrm.cms.server.site.application;

import java.util.List;

/** 留痕的一页与总数：分页信封由 HTTP 层拼，应用层只交出这两个事实。 */
public record SiteConfigChangePage(List<SiteConfigChangeView> items, long total) {
}
