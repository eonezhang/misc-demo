package cn.tripcrm.cms.server.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 全局 OpenAPI 3 / Swagger 规范配置：元信息、鉴权方案与接口分组。
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

	@Bean
	OpenAPI cmsOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("CMS Server API")
						.version("0.0.1-SNAPSHOT")
						.description("多站点内容管理系统 (Headless CMS) 接口契约文档"))
				.components(new Components()
						.addSecuritySchemes("SessionAuth", new SecurityScheme()
								.type(SecurityScheme.Type.APIKEY)
								.in(SecurityScheme.In.COOKIE)
								.name("SESSION")
								.description("基于 Redis 的 Cookie 会话认证（登录成功后自动持有或通过 Cookie 传递）"))
						.addSecuritySchemes("CsrfToken", new SecurityScheme()
								.type(SecurityScheme.Type.APIKEY)
								.in(SecurityScheme.In.HEADER)
								.name("X-XSRF-TOKEN")
								.description("CSRF 防护请求头（状态变更请求需携带，值来自 XSRF-TOKEN Cookie）")));
	}

	@Bean
	GroupedOpenApi allApi() {
		return GroupedOpenApi.builder()
				.group("all")
				.displayName("全部接口 (All)")
				.pathsToMatch("/api/**")
				.build();
	}

	@Bean
	GroupedOpenApi publicApi() {
		return GroupedOpenApi.builder()
				.group("public")
				.displayName("站点前台公开接口 (Public)")
				.pathsToMatch("/api/public/**")
				.build();
	}

	@Bean
	GroupedOpenApi adminApi() {
		return GroupedOpenApi.builder()
				.group("admin")
				.displayName("后台管理接口 (Admin)")
				.pathsToMatch("/api/admin/**")
				.build();
	}
}
