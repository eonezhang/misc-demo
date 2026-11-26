package cn.tripcrm.cms.server.search.application;

public final class HttpTransportException extends RuntimeException {

	public HttpTransportException(String message) {
		super(message);
	}

	public HttpTransportException(String message, Throwable cause) {
		super(message, cause);
	}
}
