package cn.tripcrm.cms.server.search.application;

public interface HttpClientPort {

	HttpResponsePayload execute(HttpRequestSpec request) throws HttpTransportException;
}
