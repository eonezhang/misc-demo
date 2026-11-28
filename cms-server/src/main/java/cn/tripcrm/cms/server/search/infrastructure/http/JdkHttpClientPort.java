package cn.tripcrm.cms.server.search.infrastructure.http;

import cn.tripcrm.cms.server.search.application.HttpClientPort;
import cn.tripcrm.cms.server.search.application.HttpRequestSpec;
import cn.tripcrm.cms.server.search.application.HttpResponsePayload;
import cn.tripcrm.cms.server.search.application.HttpTransportException;
import cn.tripcrm.cms.server.search.application.SearchSubmissionProperties;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
public class JdkHttpClientPort implements HttpClientPort {

	private final ExecutorService executor;
	private final HttpClient http;
	private final Duration requestTimeout;

	public JdkHttpClientPort(SearchSubmissionProperties properties) {
		this.requestTimeout = properties.requestTimeout();
		this.executor = Executors.newThreadPerTaskExecutor(
				Thread.ofVirtual().name("search-http-", 0).factory());
		this.http = HttpClient.newBuilder()
				.connectTimeout(requestTimeout)
				.executor(executor)
				.build();
	}

	@PreDestroy
	void shutdown() {
		http.close();
		executor.close();
	}

	@Override
	public HttpResponsePayload execute(HttpRequestSpec spec) throws HttpTransportException {
		HttpRequest.Builder builder = HttpRequest.newBuilder(spec.uri())
				.timeout(requestTimeout);
		spec.headers().forEach(builder::header);
		HttpRequest.BodyPublisher body = spec.body() == null
				? HttpRequest.BodyPublishers.noBody()
				: HttpRequest.BodyPublishers.ofString(spec.body(), StandardCharsets.UTF_8);
		builder.method(spec.method(), body);
		try {
			HttpResponse<String> response = http.send(builder.build(),
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			return new HttpResponsePayload(response.statusCode(), response.body());
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new HttpTransportException("search submission interrupted", interrupted);
		} catch (IOException failure) {
			throw new HttpTransportException("search submission transport failed", failure);
		}
	}
}
