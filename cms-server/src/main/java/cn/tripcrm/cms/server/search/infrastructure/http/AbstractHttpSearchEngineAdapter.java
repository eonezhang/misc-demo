package cn.tripcrm.cms.server.search.infrastructure.http;

import cn.tripcrm.cms.server.search.application.HttpClientPort;
import cn.tripcrm.cms.server.search.application.HttpRequestSpec;
import cn.tripcrm.cms.server.search.application.HttpResponsePayload;
import cn.tripcrm.cms.server.search.application.HttpTransportException;
import cn.tripcrm.cms.server.search.application.SearchEngineAdapter;
import cn.tripcrm.cms.server.search.application.SearchEngineContext;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;

import java.net.URI;

public abstract class AbstractHttpSearchEngineAdapter implements SearchEngineAdapter {

	private final HttpClientPort http;

	protected AbstractHttpSearchEngineAdapter(HttpClientPort http) {
		this.http = http;
	}

	@Override
	public final SubmissionResult submit(SearchSubmissionIntent intent, SearchEngineContext context) {
		try {
			return decodeResponse(http.execute(buildRequest(intent, context)));
		} catch (HttpTransportException failure) {
			return SubmissionResult.retryable(
					null, "HTTP_TRANSPORT_ERROR", "Request could not be completed safely; retry is allowed");
		} catch (IllegalArgumentException | IllegalStateException failure) {
			return SubmissionResult.rejected(
					null, "INVALID_CONFIGURATION", "Search engine configuration or request is invalid");
		}
	}

	protected abstract HttpRequestSpec buildRequest(SearchSubmissionIntent intent, SearchEngineContext context);

	protected abstract SubmissionResult decodeResponse(HttpResponsePayload response);

	protected static String originOf(URI uri) {
		return uri.getScheme() + "://" + uri.getRawAuthority();
	}

	protected final SubmissionResult httpResult(HttpResponsePayload response, String acceptedCode) {
		int status = response.status();
		if (status >= 200 && status < 300) {
			return SubmissionResult.accepted(status, acceptedCode);
		}
		if (status == 408 || status == 425 || status == 429 || status >= 500) {
			return SubmissionResult.retryable(status, "HTTP_" + status, null);
		}
		return SubmissionResult.rejected(status, "HTTP_" + status, null);
	}
}
