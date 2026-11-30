package cn.tripcrm.cms.server.wechat.infrastructure.http;

import cn.tripcrm.cms.server.wechat.application.port.WechatHttpClientPort;
import cn.tripcrm.cms.server.wechat.application.dto.WechatHttpRequest;
import cn.tripcrm.cms.server.wechat.application.dto.WechatHttpResponse;
import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;
import cn.tripcrm.cms.server.wechat.application.error.WechatTransportException;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** JDK HttpClient 实现，虚拟线程执行器与请求超时都由部署配置控制。 */
@Component
public class JdkWechatHttpClient implements WechatHttpClientPort {

	private final ExecutorService executor;
	private final HttpClient client;
	private final Duration timeout;

	public JdkWechatHttpClient(WechatProperties properties) {
		this.timeout = properties.requestTimeout();
		this.executor = Executors.newThreadPerTaskExecutor(
				Thread.ofVirtual().name("wechat-http-", 0).factory());
		this.client = HttpClient.newBuilder()
				.connectTimeout(timeout)
				.executor(executor)
				.build();
	}

	@PreDestroy
	void shutdown() {
		client.close();
		executor.close();
	}

	@Override
	public byte[] download(URI uri) throws WechatTransportException {
		HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(timeout)
				.header("User-Agent", "Mozilla/5.0 (compatible; CmsWechatImporter/1.0)")
				.GET()
				.build();
		try {
			HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				throw new WechatTransportException("wechat image download failed: HTTP " + response.statusCode(),
						false, null);
			}
			return response.body();
		} catch (HttpTimeoutException timeoutFailure) {
			throw new WechatTransportException("wechat image download timed out", true, timeoutFailure);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new WechatTransportException("wechat image download interrupted", true, interrupted);
		} catch (IOException failure) {
			throw new WechatTransportException("wechat image download transport failed", false, failure);
		}
	}

	@Override
	public WechatHttpResponse execute(WechatHttpRequest request) throws WechatTransportException {
		HttpRequest.Builder builder = HttpRequest.newBuilder(request.uri()).timeout(timeout);
		request.headers().forEach(builder::header);
		builder.method(request.method(), HttpRequest.BodyPublishers.ofByteArray(request.body()));
		try {
			HttpResponse<String> response = client.send(builder.build(),
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			return new WechatHttpResponse(response.statusCode(), response.body());
		} catch (HttpTimeoutException timeoutFailure) {
			throw new WechatTransportException("wechat request timed out", true, timeoutFailure);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new WechatTransportException("wechat request interrupted", true, interrupted);
		} catch (IOException failure) {
			throw new WechatTransportException("wechat request transport failed", false, failure);
		}
	}
}
