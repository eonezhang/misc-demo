package cn.tripcrm.cms.server.staff.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * 超管出生参数。密码只接受注入，绝不给默认值：没有主人比有一个写死的主人更糟。
 */
@ConfigurationProperties(prefix = "cms.security.super-admin")
public record SuperAdminProperties(String username, String password) {

	public static final String PASSWORD_ENVIRONMENT_VARIABLE = "CMS_SUPER_ADMIN_PASSWORD";

	public SuperAdminProperties {
		if (!StringUtils.hasText(password)) {
			throw new IllegalStateException("""
					Refusing to start: the initial SUPER_ADMIN password is missing. \
					Set the %s environment variable (bound to the property \
					cms.security.super-admin.password). There is no built-in default on purpose."""
					.formatted(PASSWORD_ENVIRONMENT_VARIABLE));
		}
	}
}
