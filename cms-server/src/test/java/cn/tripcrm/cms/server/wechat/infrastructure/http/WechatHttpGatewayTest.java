package cn.tripcrm.cms.server.wechat.infrastructure.http;

import cn.tripcrm.cms.server.wechat.application.port.WechatHttpClientPort;
import cn.tripcrm.cms.server.wechat.application.dto.WechatHttpRequest;
import cn.tripcrm.cms.server.wechat.application.dto.WechatHttpResponse;
import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;
import cn.tripcrm.cms.server.wechat.application.error.WechatUpstreamError;
import cn.tripcrm.cms.server.wechat.application.error.WechatUpstreamException;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.value.WechatDraft;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 用录制式 HTTP 端口验证请求形状与 errcode 分类；不访问真实微信、不需要 Docker。 */
class WechatHttpGatewayTest {

	private final RecordingHttpPort http = new RecordingHttpPort();
	private final WechatProperties properties = new WechatProperties(false, "https://api.weixin.qq.com",
			Duration.ofSeconds(5), Duration.ofSeconds(60), 4, 5, 20, Duration.ofSeconds(30), 20, 4, Map.of());
	private final WechatHttpGateway gateway = new WechatHttpGateway(http, properties, new ObjectMapper());

	@Test
	void obtainsAccessTokenThroughStableTokenEndpoint() {
		http.respond("{\"errcode\":0,\"access_token\":\"TOKEN-1\"}");
		assertThat(gateway.accessToken(new WechatCredential("wx1234567890abcdef", "secret")))
				.isEqualTo("TOKEN-1");
		WechatHttpRequest request = http.last();
		assertThat(request.uri().toString()).contains("/cgi-bin/stable_token");
		assertThat(body(request)).contains("\"appid\":\"wx1234567890abcdef\"")
				.contains("\"grant_type\":\"client_credential\"");
	}

	@Test
	void translatesAuthenticationErrCodeIntoStableCategory() {
		http.respond("{\"errcode\":40001,\"errmsg\":\"invalid credential\"}");
		assertThatThrownBy(() -> gateway.accessToken(new WechatCredential("wx1234567890abcdef", "bad")))
				.isInstanceOf(WechatUpstreamException.class)
				.satisfies(failure -> assertThat(((WechatUpstreamException) failure).kind())
						.isEqualTo(WechatUpstreamError.AUTH));
	}

	@Test
	void createsDraftWithRequiredArticleFields() {
		http.respond("{\"errcode\":0,\"media_id\":\"MEDIA-9\"}");
		WechatDraft draft = new WechatDraft("标题", "编辑部", "摘要", "<p>正文</p>",
				"https://cms.example/articles/demo", "COVER-1", false, false);
		assertThat(gateway.createDraft("TOKEN", draft)).isEqualTo("MEDIA-9");
		WechatHttpRequest request = http.last();
		assertThat(request.uri().toString()).contains("/cgi-bin/draft/add").contains("access_token=TOKEN");
		assertThat(body(request)).contains("\"thumb_media_id\":\"COVER-1\"")
				.contains("\"content_source_url\":\"https://cms.example/articles/demo\"")
				.contains("\"content\":\"<p>正文</p>\"");
	}

	private static String body(WechatHttpRequest request) {
		return new String(request.body(), StandardCharsets.UTF_8);
	}

	private static final class RecordingHttpPort implements WechatHttpClientPort {

		private final Deque<WechatHttpResponse> responses = new ArrayDeque<>();
		private final List<WechatHttpRequest> requests = new ArrayList<>();

		void respond(String body) {
			responses.addLast(new WechatHttpResponse(200, body));
		}

		WechatHttpRequest last() {
			return requests.getLast();
		}

		@Override
		public WechatHttpResponse execute(WechatHttpRequest request) {
			requests.add(request);
			return responses.pollFirst();
		}

		@Override
		public byte[] download(java.net.URI uri) {
			return new byte[0];
		}
	}
}
