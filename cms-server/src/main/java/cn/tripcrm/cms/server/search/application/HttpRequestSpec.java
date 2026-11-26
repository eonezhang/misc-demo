package cn.tripcrm.cms.server.search.application;

import java.net.URI;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record HttpRequestSpec(String method, URI uri, Map<String, String> headers, String body) {

	private static final Set<String> SUPPORTED_METHODS = Set.of("GET", "POST", "PUT", "PATCH", "DELETE");

	public HttpRequestSpec {
		method = Objects.requireNonNull(method, "method").toUpperCase();
		if (!SUPPORTED_METHODS.contains(method)) {
			throw new IllegalArgumentException("unsupported HTTP method: " + method);
		}
		Objects.requireNonNull(uri, "uri");
		headers = Map.copyOf(Objects.requireNonNull(headers, "headers"));
	}

	public static HttpRequestSpec post(URI uri, Map<String, String> headers, String body) {
		return new HttpRequestSpec("POST", uri, headers, Objects.requireNonNull(body, "body"));
	}

	public static HttpRequestSpec put(URI uri, Map<String, String> headers) {
		return new HttpRequestSpec("PUT", uri, headers, "");
	}
}
