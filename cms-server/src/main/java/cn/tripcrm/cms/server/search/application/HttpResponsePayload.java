package cn.tripcrm.cms.server.search.application;

import java.util.Objects;

public record HttpResponsePayload(int status, String body) {

	public HttpResponsePayload {
		Objects.requireNonNull(body, "body");
	}
}
