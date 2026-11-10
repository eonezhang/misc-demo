package cn.tripcrm.cms.server.common;

import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.net.http.HttpResponse;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 15：OpenAPI 契约必须是真实注册端点的完整集合。
 *
 * <p>只断言两件外部可观察的事：文档能生成（不是 500），以及文档里的路径集合与
 * Spring MVC 实际注册的 {@code /api/**} 端点一一对应。新增控制器却忘记进入文档会让这个测试失败。
 */
class OpenApiContractApiTest extends HttpApiSeamTest {

	@Autowired
	@Qualifier("requestMappingHandlerMapping")
	private RequestMappingHandlerMapping mappings;

	@Test
	void openApiDocumentIsGeneratedAndCoversEveryRegisteredApiEndpoint() throws Exception {
		HttpResponse<String> document = get("/v3/api-docs");
		assertThat(document.statusCode()).as("文档生成不报错").isEqualTo(200);

		Map<String, Object> json = jsonOf(document);
		assertThat(json).containsKey("openapi").containsKey("info");

		@SuppressWarnings("unchecked")
		Map<String, Object> info = (Map<String, Object>) json.get("info");
		assertThat(info.get("title")).isEqualTo("CMS Server API");

		@SuppressWarnings("unchecked")
		Map<String, Object> components = (Map<String, Object>) json.get("components");
		assertThat(components).isNotNull();
		@SuppressWarnings("unchecked")
		Map<String, Object> securitySchemes = (Map<String, Object>) components.get("securitySchemes");
		assertThat(securitySchemes).containsKeys("SessionAuth", "CsrfToken");

		@SuppressWarnings("unchecked")
		Map<String, Object> paths = (Map<String, Object>) json.get("paths");
		assertThat(paths).isNotNull();

		Set<String> registered = mappings.getHandlerMethods().keySet().stream()
				.flatMap(infoMethod -> infoMethod.getPatternValues().stream())
				.filter(path -> path.startsWith("/api/"))
				.collect(Collectors.toSet());
		assertThat(registered).isNotEmpty();
		assertThat(paths.keySet()).containsExactlyInAnyOrderElementsOf(registered);
	}

	@Test
	void openApiGroupsPartitionPublicAndAdminEndpoints() throws Exception {
		HttpResponse<String> publicDoc = get("/v3/api-docs/public");
		assertThat(publicDoc.statusCode()).isEqualTo(200);
		@SuppressWarnings("unchecked")
		Map<String, Object> publicPaths = (Map<String, Object>) jsonOf(publicDoc).get("paths");
		assertThat(publicPaths.keySet()).allMatch(path -> path.startsWith("/api/public/"));

		HttpResponse<String> adminDoc = get("/v3/api-docs/admin");
		assertThat(adminDoc.statusCode()).isEqualTo(200);
		@SuppressWarnings("unchecked")
		Map<String, Object> adminPaths = (Map<String, Object>) jsonOf(adminDoc).get("paths");
		assertThat(adminPaths.keySet()).allMatch(path -> path.startsWith("/api/admin/"));
	}
}
