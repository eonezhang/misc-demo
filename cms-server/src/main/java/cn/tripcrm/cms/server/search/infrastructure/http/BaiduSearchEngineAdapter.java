package cn.tripcrm.cms.server.search.infrastructure.http;

import cn.tripcrm.cms.server.search.application.HttpClientPort;
import cn.tripcrm.cms.server.search.application.HttpRequestSpec;
import cn.tripcrm.cms.server.search.application.HttpResponsePayload;
import cn.tripcrm.cms.server.search.application.SearchEngineContext;
import cn.tripcrm.cms.server.search.domain.SearchChangeType;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
public class BaiduSearchEngineAdapter extends AbstractHttpSearchEngineAdapter {

	public static final String ENGINE_CODE = "baidu";
	private static final String DEFAULT_ENDPOINT = "https://data.zz.baidu.com/urls";

	private final ObjectMapper json;

	public BaiduSearchEngineAdapter(HttpClientPort http, ObjectMapper json) {
		super(http);
		this.json = json;
	}

	@Override
	public String engineCode() {
		return ENGINE_CODE;
	}

	@Override
	public boolean supports(SearchChangeType changeType) {
		return changeType == SearchChangeType.UPSERT;
	}

	@Override
	protected HttpRequestSpec buildRequest(SearchSubmissionIntent intent, SearchEngineContext context) {
		URI publicUri = URI.create(intent.publicUrl());
		String siteUrl = context.valueOr("site-url", originOf(publicUri));
		String token = context.require("token");
		String endpoint = context.valueOr("endpoint", DEFAULT_ENDPOINT);
		URI uri = URI.create(endpoint + querySeparator(endpoint)
				+ "site=" + encodeQueryValue(siteUrl)
				+ "&token=" + encodeQueryValue(token));
		return HttpRequestSpec.post(uri,
				Map.of("Content-Type", "text/plain; charset=utf-8"),
				intent.publicUrl());
	}

	@Override
	protected SubmissionResult decodeResponse(HttpResponsePayload response) {
		if (response.status() < 200 || response.status() >= 300) {
			return httpResult(response, "BAIDU_ACCEPTED");
		}
		try {
			JsonNode body = json.readTree(response.body());
			JsonNode error = body.get("error");
			if (error != null && !error.isNull()) {
				return SubmissionResult.rejected(response.status(), "BAIDU_ERROR_" + errorCode(error), null);
			}
			JsonNode success = body.get("success");
			if (success != null && success.isNumber() && success.intValue() > 0) {
				return SubmissionResult.accepted(response.status(), "BAIDU_ACCEPTED");
			}
			return SubmissionResult.retryable(response.status(), "BAIDU_INVALID_RESPONSE", null);
		} catch (JacksonException invalidResponse) {
			return SubmissionResult.retryable(response.status(), "BAIDU_INVALID_RESPONSE", null);
		}
	}

	private static String querySeparator(String endpoint) {
		return endpoint.indexOf('?') >= 0 ? "&" : "?";
	}

	private static String encodeQueryValue(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
	}

	private static String errorCode(JsonNode error) {
		return error.isNumber() ? Integer.toString(error.intValue()) : "REQUEST_REJECTED";
	}
}
