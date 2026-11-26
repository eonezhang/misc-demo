package cn.tripcrm.cms.server.search.infrastructure.http;

import cn.tripcrm.cms.server.search.application.HttpClientPort;
import cn.tripcrm.cms.server.search.application.HttpRequestSpec;
import cn.tripcrm.cms.server.search.application.HttpResponsePayload;
import cn.tripcrm.cms.server.search.application.SearchEngineContext;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
public class GoogleSitemapSearchEngineAdapter extends AbstractHttpSearchEngineAdapter {

	public static final String ENGINE_CODE = "google-sitemap";
	private static final String DEFAULT_ENDPOINT = "https://www.googleapis.com/webmasters/v3/sites";

	public GoogleSitemapSearchEngineAdapter(HttpClientPort http) {
		super(http);
	}

	@Override
	public String engineCode() {
		return ENGINE_CODE;
	}

	@Override
	protected HttpRequestSpec buildRequest(SearchSubmissionIntent intent, SearchEngineContext context) {
		URI publicUri = URI.create(intent.publicUrl());
		String origin = originOf(publicUri);
		String sitePropertyUrl = context.valueOr("site-property-url", origin + "/");
		String sitemapUrl = context.valueOr("sitemap-url", origin + "/sitemap.xml");
		String endpoint = withoutTrailingSlash(context.valueOr("endpoint", DEFAULT_ENDPOINT));
		URI uri = URI.create(endpoint + "/" + encodePathSegment(sitePropertyUrl)
				+ "/sitemaps/" + encodePathSegment(sitemapUrl));
		return HttpRequestSpec.put(uri, Map.of(
				"Authorization", "Bearer " + context.require("access-token"),
				"Content-Type", "application/json; charset=utf-8"));
	}

	@Override
	protected SubmissionResult decodeResponse(HttpResponsePayload response) {
		return httpResult(response, "GOOGLE_SITEMAP_ACCEPTED");
	}

	private static String withoutTrailingSlash(String value) {
		return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
	}

	private static String encodePathSegment(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
	}
}
