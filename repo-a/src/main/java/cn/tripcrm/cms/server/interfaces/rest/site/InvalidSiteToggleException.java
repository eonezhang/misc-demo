package cn.tripcrm.cms.server.interfaces.rest.site;

/** 站点启停请求体缺少 enabled 标志：HTTP 请求层的不合法入参，不是领域不变式。 */
public class InvalidSiteToggleException extends RuntimeException {

	public InvalidSiteToggleException() {
		super("a site toggle needs an 'enabled' boolean");
	}
}
