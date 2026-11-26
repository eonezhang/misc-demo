package cn.tripcrm.cms.server.search.infrastructure.http;

import cn.tripcrm.cms.server.search.application.HttpClientPort;
import cn.tripcrm.cms.server.search.application.HttpRequestSpec;
import cn.tripcrm.cms.server.search.application.HttpResponsePayload;
import cn.tripcrm.cms.server.search.application.SearchEngineContext;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class IndexNowSearchEngineAdapter extends AbstractHttpSearchEngineAdapter {

	public static final String ENGINE_CODE = "indexnow";
	private static final String DEFAULT_ENDPOINT = "https://api.indexnow.org/indexnow";

	private final ObjectMapper json;

	public IndexNowSearchEngineAdapter(HttpClientPort http, ObjectMapper json) {
		super(http);
		this.json = json;
	}

	@Override
	public String engineCode() {
		return ENGINE_CODE;
	}

	@Override
	protected HttpRequestSpec buildRequest(SearchSubmissionIntent intent, SearchEngineContext context) {
		URI publicUri = URI.create(intent.publicUrl());
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("host", publicUri.getHost());
		payload.put("key", context.require("key"));
		String keyLocation = context.valueOr("key-location", "");
		if (!keyLocation.isBlank()) {
			payload.put("keyLocation", keyLocation);
		}
		payload.put("urlList", List.of(intent.publicUrl()));
		try {
			return HttpRequestSpec.post(
					URI.create(context.valueOr("endpoint", DEFAULT_ENDPOINT)),
					Map.of("Content-Type", "application/json; charset=utf-8"),
					json.writeValueAsString(payload));
		} catch (JacksonException failure) {
			throw new IllegalStateException("IndexNow payload could not be encoded", failure);
		}
	}

	@Override
	protected SubmissionResult decodeResponse(HttpResponsePayload response) {
		return httpResult(response, "INDEXNOW_ACCEPTED");
	}
}
