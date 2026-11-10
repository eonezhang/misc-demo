package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.application.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.staff.Permission;
import org.springframework.stereotype.Component;

/**
 * 文章相关用例共用的站点边界：不是本站成员一律 404（不泄露站点是否存在），
 * 是成员但没有所需 Permission 时 403。判定只看 Permission，不看 Role 名。
 */
@Component
public class ArticleSiteAccess {

	private final SiteContextAuthorizer authorizer;

	public ArticleSiteAccess(SiteContextAuthorizer authorizer) {
		this.authorizer = authorizer;
	}

	/** 只要求是本站成员；非成员 404。 */
	public Site requireMember(String siteCode, long actorId) {
		return authorizer.requireMember(siteCode, actorId);
	}

	/** 成员校验与权限校验合成一次成员查询；非成员 404，缺权限 403。 */
	public Site requirePermission(String siteCode, long actorId, Permission required) {
		return authorizer.requirePermission(siteCode, actorId, required, ArticleAccessDeniedException::new);
	}

	/** 审核类权限（approve / reject / reviewRecord:read）的拒绝保持同一 403 错误体。 */
	public Site requireReviewPermission(String siteCode, long actorId, Permission required) {
		return authorizer.requirePermission(siteCode, actorId, required, ReviewAccessDeniedException::new);
	}

	public boolean hasPermission(Site site, long actorId, Permission permission) {
		return authorizer.hasPermission(site, actorId, permission);
	}
}
