package cn.tripcrm.cms.server.site.application;

import cn.tripcrm.cms.server.site.domain.Site;

import java.lang.ScopedValue;

/**
 * 一次请求里当前站点的不可变上下文：由 PublicSiteFilter 这个 once-per-request 过滤器绑定，
 * 读取统一走这里的 currentSite()（application 层），替代任何自研 ThreadLocal。
 *
 * <p>本期只有公开路径需要解析单个站点；按 spec 的 ScopedValue 规划，currentStaffAccount 与
 * correlationId、以及 /api/admin/sites/{code}/... 这类按站点隔离的后台请求，随工单 04 引入
 * 时再扩展进同一个 once-per-request 绑定点，届时 domain/application 层同样从这里读取。
 */
public final class SiteContext {

	public static final ScopedValue<Site> CURRENT_SITE = ScopedValue.newInstance();

	private SiteContext() {
	}

	public static Site currentSite() {
		return CURRENT_SITE.get();
	}
}
