package cn.tripcrm.cms.server.domain.staff;

/** 系统中可被授予的最小操作单位。判定只看 Permission，不看 Role 名。 */
public enum Permission {

	SITE_CREATE("site:create"),
	SITE_DISABLE("site:disable"),
	SITE_MEMBERSHIP_MANAGE("siteMembership:manage");

	private final String code;

	Permission(String code) {
		this.code = code;
	}

	public String code() {
		return code;
	}

	@Override
	public String toString() {
		return code;
	}
}
