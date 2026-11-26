package cn.tripcrm.cms.server.search.infrastructure.http;

import cn.tripcrm.cms.server.search.application.HttpClientPort;
import cn.tripcrm.cms.server.search.application.HttpRequestSpec;
import cn.tripcrm.cms.server.search.application.HttpResponsePayload;
import cn.tripcrm.cms.server.search.application.HttpTransportException;
import cn.tripcrm.cms.server.search.application.SearchEngineContext;
import cn.tripcrm.cms.server.search.domain.SearchChangeType;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SubmissionOutcome;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SearchEngineHttpAdapterTest {

	private static final SearchSubmissionIntent INTENT = new SearchSubmissionIntent(
			21L, "news", "ARTICLE", 8L, SearchChangeType.UPSERT,
			"https://news.example.test/articles/extend-search", 4L,
			Instant.parse("2026-11-26T12:00:00Z"));

	private final ObjectMapper json = new ObjectMapper();

	@Test
	void baiduBuildsActivePushRequestAndDecodesSuccess() {
		CapturingHttp http = new CapturingHttp(new HttpResponsePayload(200, "{\"success\":1,\"remain\":9}"));
		BaiduSearchEngineAdapter adapter = new BaiduSearchEngineAdapter(http, json);
		SearchEngineContext context = new SearchEngineContext("baidu", "news", Map.of(
				"token", "baidu-secret", "site-url", "https://news.example.test"));

		SubmissionResult result = adapter.submit(INTENT, context);

		assertThat(result.outcome()).isEqualTo(SubmissionOutcome.ACCEPTED);
		assertThat(http.request.method()).isEqualTo("POST");
		assertThat(http.request.uri().getRawQuery())
				.contains("site=https%3A%2F%2Fnews.example.test", "token=baidu-secret");
		assertThat(http.request.body()).isEqualTo(INTENT.publicUrl());
		assertThat(http.request.headers()).containsEntry("Content-Type", "text/plain; charset=utf-8");
	}

	@Test
	void baiduProviderErrorsArePermanentWhileRateLimitsAreRetryable() {
		CapturingHttp rejectedHttp = new CapturingHttp(
				new HttpResponsePayload(200, "{\"error\":400,\"message\":\"invalid\"}"));
		BaiduSearchEngineAdapter adapter = new BaiduSearchEngineAdapter(rejectedHttp, json);
		SearchEngineContext context = new SearchEngineContext("baidu", "news",
				Map.of("token", "baidu-secret"));

		assertThat(adapter.submit(INTENT, context).outcome()).isEqualTo(SubmissionOutcome.REJECTED);

		CapturingHttp throttledHttp = new CapturingHttp(new HttpResponsePayload(429, ""));
		BaiduSearchEngineAdapter throttled = new BaiduSearchEngineAdapter(throttledHttp, json);
		assertThat(throttled.submit(INTENT, context).outcome()).isEqualTo(SubmissionOutcome.RETRYABLE);
	}

	@Test
	void indexNowSubmitsOneUrlAndAcceptsPendingKeyValidation() throws Exception {
		CapturingHttp http = new CapturingHttp(new HttpResponsePayload(202, ""));
		IndexNowSearchEngineAdapter adapter = new IndexNowSearchEngineAdapter(http, json);
		SearchEngineContext context = new SearchEngineContext("indexnow", "news", Map.of(
				"key", "indexnow-key",
				"endpoint", "https://search.example.test/indexnow",
				"key-location", "https://news.example.test/indexnow-key.txt"));

		SubmissionResult result = adapter.submit(INTENT, context);

		assertThat(result.outcome()).isEqualTo(SubmissionOutcome.ACCEPTED);
		assertThat(http.request.uri()).isEqualTo(URI.create("https://search.example.test/indexnow"));
		JsonNode payload = json.readTree(http.request.body());
		assertThat(payload.get("host").stringValue()).isEqualTo("news.example.test");
		assertThat(payload.get("key").stringValue()).isEqualTo("indexnow-key");
		assertThat(payload.get("urlList").get(0).stringValue()).isEqualTo(INTENT.publicUrl());
		assertThat(payload.get("keyLocation").stringValue())
				.isEqualTo("https://news.example.test/indexnow-key.txt");
	}

	@Test
	void googleAdapterSubmitsTheSitemapWithAnEncodedPropertyAndSitemapUrl() {
		CapturingHttp http = new CapturingHttp(new HttpResponsePayload(200, ""));
		GoogleSitemapSearchEngineAdapter adapter = new GoogleSitemapSearchEngineAdapter(http);
		SearchEngineContext context = new SearchEngineContext("google-sitemap", "news", Map.of(
				"access-token", "google-token",
				"endpoint", "https://google.example.test/webmasters/v3/sites"));

		SubmissionResult result = adapter.submit(INTENT, context);

		assertThat(result.outcome()).isEqualTo(SubmissionOutcome.ACCEPTED);
		assertThat(http.request.method()).isEqualTo("PUT");
		assertThat(http.request.uri().getRawPath())
				.contains("https%3A%2F%2Fnews.example.test%2F", "sitemaps/")
				.contains("https%3A%2F%2Fnews.example.test%2Fsitemap.xml");
		assertThat(http.request.headers()).containsEntry("Authorization", "Bearer google-token");
	}

	@Test
	void transportFailureIsAlwaysClassifiedAsRetryable() {
		HttpClientPort http = request -> {
			throw new HttpTransportException("transport failed");
		};
		IndexNowSearchEngineAdapter adapter = new IndexNowSearchEngineAdapter(http, json);
		SearchEngineContext context = new SearchEngineContext("indexnow", "news",
				Map.of("key", "indexnow-key"));

		assertThat(adapter.submit(INTENT, context).outcome()).isEqualTo(SubmissionOutcome.RETRYABLE);
	}

	private static final class CapturingHttp implements HttpClientPort {

		private final HttpResponsePayload response;
		private HttpRequestSpec request;

		private CapturingHttp(HttpResponsePayload response) {
			this.response = response;
		}

		@Override
		public HttpResponsePayload execute(HttpRequestSpec request) {
			this.request = request;
			return response;
		}
	}
}
