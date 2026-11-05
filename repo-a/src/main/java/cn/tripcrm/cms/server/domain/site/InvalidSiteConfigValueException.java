package cn.tripcrm.cms.server.domain.site;

/** 保存的配置值违反该键自身的规则；字段级问题码随异常一起交给 HTTP 层。 */
public class InvalidSiteConfigValueException extends RuntimeException {

	private final SiteConfigKey key;
	private final SiteConfigProblem problem;

	public InvalidSiteConfigValueException(SiteConfigKey key, SiteConfigProblem problem) {
		super("site config '" + key.code() + "' rejected: " + problem);
		this.key = key;
		this.problem = problem;
	}

	public SiteConfigKey key() {
		return key;
	}

	public SiteConfigProblem problem() {
		return problem;
	}
}
