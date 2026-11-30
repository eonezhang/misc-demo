package cn.tripcrm.cms.server.wechat.infrastructure.http;

import cn.tripcrm.cms.server.wechat.application.port.WechatHttpClientPort;
import cn.tripcrm.cms.server.wechat.application.dto.WechatHttpRequest;
import cn.tripcrm.cms.server.wechat.application.dto.WechatHttpResponse;
import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;
import cn.tripcrm.cms.server.wechat.application.error.WechatUpstreamError;
import cn.tripcrm.cms.server.wechat.application.error.WechatUpstreamException;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.value.WechatDraft;
import cn.tripcrm.cms.server.wechat.domain.port.WechatGateway;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublicationResult;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishStatus;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteArticle;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteArticleSummary;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemotePage;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteSource;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 公众号 HTTP API 的唯一出站适配器；所有微信错误在这里被翻译成稳定的分类异常。 */
@Component
public class WechatHttpGateway implements WechatGateway {

	private static final String BOUNDARY_PREFIX = "----cmsWechatBoundary";

	private final WechatHttpClientPort http;
	private final WechatProperties properties;
	private final ObjectMapper json;

	public WechatHttpGateway(WechatHttpClientPort http, WechatProperties properties, ObjectMapper json) {
		this.http = http;
		this.properties = properties;
		this.json = json;
	}

	@Override
	public String accessToken(WechatCredential credential) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("grant_type", "client_credential");
		body.put("appid", credential.appId());
		body.put("secret", credential.appSecret());
		body.put("force_refresh", false);
		String value = text(parse(postJson(URI.create(properties.apiBaseUrl() + "/cgi-bin/stable_token"),
				json(body))), "access_token");
		if (value.isBlank()) {
			throw new WechatUpstreamException(WechatUpstreamError.AUTH, "微信未返回 access_token");
		}
		return value;
	}

	@Override
	public String uploadContentImage(String accessToken, byte[] bytes, String contentType) {
		String url = text(parse(postMultipart(withToken("/cgi-bin/media/uploadimg", accessToken),
				multipart(bytes, contentType))), "url");
		if (url.isBlank()) {
			throw new WechatUpstreamException(WechatUpstreamError.CONTENT, "微信未返回图片地址");
		}
		return url;
	}

	@Override
	public String uploadCoverMaterial(String accessToken, byte[] bytes, String contentType) {
		URI uri = withToken("/cgi-bin/material/add_material?type=image", accessToken);
		String mediaId = text(parse(postMultipart(uri, multipart(bytes, contentType))), "media_id");
		if (mediaId.isBlank()) {
			throw new WechatUpstreamException(WechatUpstreamError.CONTENT, "微信未返回封面素材 ID");
		}
		return mediaId;
	}

	@Override
	public String createDraft(String accessToken, WechatDraft draft) {
		Map<String, Object> body = Map.of("articles", List.of(articleBody(draft)));
		String mediaId = text(parse(postJson(withToken("/cgi-bin/draft/add", accessToken),
				json(body))), "media_id");
		if (mediaId.isBlank()) {
			throw new WechatUpstreamException(WechatUpstreamError.CONTENT, "微信未返回草稿 ID");
		}
		return mediaId;
	}

	@Override
	public void updateDraft(String accessToken, String mediaId, WechatDraft draft) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("media_id", mediaId);
		body.put("index", 0);
		body.put("articles", articleBody(draft));
		postJson(withToken("/cgi-bin/draft/update", accessToken), json(body));
	}

	@Override
	public Instant draftUpdatedAt(String accessToken, String mediaId) {
		int count = 20;
		int maxOffset = 500;
		for (int offset = 0; offset < maxOffset; offset += count) {
			JsonNode body = remotePage(accessToken, WechatRemoteSource.DRAFT, offset, count, true);
			JsonNode array = body.path("item");
			if (!array.isArray()) {
				return null;
			}
			for (JsonNode item : array) {
				if (mediaId.equals(text(item, "media_id"))) {
					return instant(item.path("update_time").asLong());
				}
			}
			int total = body.path("total_count").asInt(0);
			if (offset + count >= total) {
				break;
			}
		}
		return null;
	}

	@Override
	public void deleteDraft(String accessToken, String mediaId) {
		postJson(withToken("/cgi-bin/draft/delete", accessToken), json(Map.of("media_id", mediaId)));
	}

	@Override
	public String submitPublication(String accessToken, String mediaId) {
		String publishId = text(parse(postJson(withToken("/cgi-bin/freepublish/submit", accessToken),
				json(Map.of("media_id", mediaId)))), "publish_id");
		if (publishId.isBlank()) {
			throw new WechatUpstreamException(WechatUpstreamError.UNAVAILABLE, "微信未返回发布任务 ID");
		}
		return publishId;
	}

	@Override
	public WechatPublicationResult publicationStatus(String accessToken, String publishId) {
		JsonNode body = parse(postJson(withToken("/cgi-bin/freepublish/get", accessToken),
				json(Map.of("publish_id", publishId))));
		int status = body.path("publish_status").asInt(3);
		String articleId = text(body, "article_id");
		String url = "";
		JsonNode details = body.path("article_detail").path("item");
		if (details.isArray() && !details.isEmpty()) {
			url = details.get(0).path("article_url").asString("");
		}
		return new WechatPublicationResult(publishId, WechatPublishStatus.fromWeChatCode(status),
				articleId.isBlank() ? null : articleId, url.isBlank() ? null : url);
	}

	@Override
	public WechatRemotePage listRemote(String accessToken, WechatRemoteSource source, int offset, int count) {
		JsonNode body = remotePage(accessToken, source, offset, count, true);
		int total = body.path("total_count").asInt(0);
		List<WechatRemoteArticleSummary> items = new ArrayList<>();
		JsonNode array = body.path("item");
		if (array.isArray()) {
			for (JsonNode item : array) {
				items.add(remoteSummary(source, item));
			}
		}
		return new WechatRemotePage(items, total, offset / Math.max(1, count), count);
	}

	@Override
	public WechatRemoteArticle getRemoteArticle(String accessToken, WechatRemoteSource source, String sourceId) {
		if (source == WechatRemoteSource.DRAFT) {
			JsonNode body = parse(postJson(withToken("/cgi-bin/draft/get", accessToken),
					json(Map.of("media_id", sourceId))));
			JsonNode news = body.path("news_item");
			JsonNode first = news.isArray() && !news.isEmpty() ? news.get(0) : news;
			return remoteArticle(source, sourceId, first, null);
		}
		// freepublish 没有按 article_id 取单篇的接口，只能翻发布列表；设硬上限防止无界调用。
		int count = 20;
		int maxOffset = 500;
		for (int offset = 0; offset < maxOffset; offset += count) {
			JsonNode body = remotePage(accessToken, source, offset, count, false);
			JsonNode array = body.path("item");
			if (!array.isArray()) {
				break;
			}
			for (JsonNode item : array) {
				if (sourceId.equals(text(item, "article_id"))) {
					JsonNode news = item.path("content").path("news_item");
					JsonNode first = news.isArray() && !news.isEmpty() ? news.get(0) : news;
					return remoteArticle(source, sourceId, first, text(item, "url"));
				}
			}
			int total = body.path("total_count").asInt(0);
			if (offset + count >= total) {
				break;
			}
		}
		throw new WechatUpstreamException(WechatUpstreamError.CONTENT,
				WechatErrorCode.WECHAT_REMOTE_ARTICLE_NOT_FOUND.code());
	}

	@Override
	public byte[] downloadImage(String url) {
		try {
			return http.download(URI.create(url));
		} catch (IllegalArgumentException failure) {
			throw new WechatUpstreamException(WechatUpstreamError.CONTENT, "远程图片地址无效");
		}
	}

	private JsonNode remotePage(String accessToken, WechatRemoteSource source, int offset, int count,
			boolean noContent) {
		String path = source == WechatRemoteSource.DRAFT
				? "/cgi-bin/draft/batchget" : "/cgi-bin/freepublish/batchget";
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("offset", offset);
		body.put("count", count);
		body.put("no_content", noContent ? 1 : 0);
		return parse(postJson(withToken(path, accessToken), json(body)));
	}

	private static WechatRemoteArticleSummary remoteSummary(WechatRemoteSource source, JsonNode item) {
		JsonNode news = item.path("content").path("news_item");
		JsonNode first = news.isArray() && !news.isEmpty() ? news.get(0) : news;
		if (first.isMissingNode()) {
			first = item;
		}
		String sourceId = source == WechatRemoteSource.DRAFT
				? text(item, "media_id") : text(item, "article_id");
		return new WechatRemoteArticleSummary(source, sourceId, text(first, "title"), text(first, "author"),
				text(first, "digest"), text(first, "thumb_url"), instant(item.path("update_time").asLong()),
				false, null, text(item, "url"));
	}

	private static WechatRemoteArticle remoteArticle(WechatRemoteSource source, String sourceId, JsonNode first,
			String remoteUrl) {
		if (first.isMissingNode() || first.isNull()) {
			throw new WechatUpstreamException(WechatUpstreamError.CONTENT,
					WechatErrorCode.WECHAT_REMOTE_ARTICLE_NOT_FOUND.code());
		}
		String cover = text(first, "thumb_url");
		if (cover.isBlank()) {
			cover = firstImageUrl(text(first, "content"));
		}
		return new WechatRemoteArticle(source, sourceId, text(first, "title"), text(first, "author"),
				text(first, "digest"), text(first, "content"), text(first, "content_source_url"), cover,
				instant(first.path("update_time").asLong()), remoteUrl);
	}

	private static String firstImageUrl(String html) {
		java.util.regex.Matcher matcher = java.util.regex.Pattern
				.compile("(?:src|data-src)\\s*=\\s*[\"']([^\"']+)[\"']", java.util.regex.Pattern.CASE_INSENSITIVE)
				.matcher(html == null ? "" : html);
		return matcher.find() ? matcher.group(1) : "";
	}

	private static Instant instant(long epochSeconds) {
		return epochSeconds <= 0 ? null : Instant.ofEpochSecond(epochSeconds);
	}

	private Map<String, Object> articleBody(WechatDraft draft) {
		Map<String, Object> article = new LinkedHashMap<>();
		article.put("title", draft.title());
		article.put("author", draft.author() == null ? "" : draft.author());
		article.put("digest", draft.digest() == null ? "" : draft.digest());
		article.put("content", draft.contentHtml());
		article.put("content_source_url", draft.contentSourceUrl() == null ? "" : draft.contentSourceUrl());
		article.put("thumb_media_id", draft.thumbMediaId());
		article.put("need_open_comment", draft.needOpenComment() ? 1 : 0);
		article.put("only_fans_can_comment", draft.onlyFansCanComment() ? 1 : 0);
		return article;
	}

	private URI withToken(String path, String accessToken) {
		String separator = path.contains("?") ? "&" : "?";
		return URI.create(properties.apiBaseUrl() + path + separator + "access_token="
				+ URLEncoder.encode(accessToken, StandardCharsets.UTF_8));
	}

	private String postJson(URI uri, String body) {
		return post(uri, "application/json; charset=utf-8", body.getBytes(StandardCharsets.UTF_8));
	}

	private String postMultipart(URI uri, MultipartBody body) {
		return post(uri, body.contentType(), body.body());
	}

	private String post(URI uri, String contentType, byte[] body) {
		WechatHttpResponse response = http.execute(
				WechatHttpRequest.post(uri, Map.of("Content-Type", contentType), body));
		if (response.status() < 200 || response.status() >= 300) {
			throw new WechatUpstreamException(WechatUpstreamError.UNAVAILABLE,
					"公众号接口返回 HTTP " + response.status());
		}
		JsonNode parsed = parse(response.body());
		int errCode = parsed.path("errcode").asInt(0);
		if (errCode != 0) {
			WechatUpstreamError kind = WechatUpstreamError.ofErrCode(errCode);
			throw new WechatUpstreamException(kind, errCode, safeMessage(kind));
		}
		return response.body();
	}

	private JsonNode parse(String body) {
		try {
			return json.readTree(body);
		} catch (JacksonException failure) {
			throw new WechatUpstreamException(WechatUpstreamError.UNAVAILABLE,
					"公众号接口返回了无法解析的响应");
		}
	}

	private static String text(JsonNode body, String field) {
		return body.path(field).asString("");
	}

	private static String safeMessage(WechatUpstreamError kind) {
		return switch (kind) {
			case AUTH -> "公众号凭证或服务器 IP 白名单配置有误";
			case FREQUENCY -> "公众号接口调用频率或发布配额已达上限";
			case CONTENT -> "公众号拒绝了本次内容，请检查标题、正文与素材";
			case TIMEOUT -> "公众号接口响应超时";
			default -> "公众号接口暂不可用";
		};
	}

	private String json(Map<String, Object> body) {
		try {
			return json.writeValueAsString(body);
		} catch (JacksonException failure) {
			throw new IllegalStateException("failed to serialize wechat request", failure);
		}
	}

	private MultipartBody multipart(byte[] bytes, String contentType) {
		String boundary = BOUNDARY_PREFIX + UUID.randomUUID().toString().replace("-", "");
		try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			write(output, "--" + boundary + "\r\n");
			write(output, "Content-Disposition: form-data; name=\"media\"; filename=\"image."
					+ extensionOf(contentType) + "\"\r\n");
			write(output, "Content-Type: " + contentType + "\r\n\r\n");
			output.write(bytes);
			write(output, "\r\n--" + boundary + "--\r\n");
			return new MultipartBody(output.toByteArray(), "multipart/form-data; boundary=" + boundary);
		} catch (IOException impossible) {
			throw new IllegalStateException("failed to build multipart body", impossible);
		}
	}

	private static void write(ByteArrayOutputStream output, String value) throws IOException {
		output.write(value.getBytes(StandardCharsets.UTF_8));
	}

	private static String extensionOf(String contentType) {
		return switch (contentType) {
			case "image/png" -> "png";
			case "image/gif" -> "gif";
			case "image/webp" -> "webp";
			default -> "jpg";
		};
	}

	private record MultipartBody(byte[] body, String contentType) {
	}
}
