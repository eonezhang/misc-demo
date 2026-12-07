package cn.tripcrm.cms.server.wechat.application.job;

import cn.tripcrm.cms.server.wechat.application.port.WechatCredentialPort;
import cn.tripcrm.cms.server.wechat.application.port.WechatHtmlToMarkdownPort;
import cn.tripcrm.cms.server.wechat.application.port.WechatSitePort;
import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;
import cn.tripcrm.cms.server.wechat.application.WechatTokenService;

import cn.tripcrm.cms.server.article.application.write.ArticleAdministration;
import cn.tripcrm.cms.server.article.application.dto.ArticleCommand;
import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.media.application.MediaAssetView;
import cn.tripcrm.cms.server.media.application.MediaUploadService;
import cn.tripcrm.cms.server.media.application.UploadedFile;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.port.WechatGateway;
import cn.tripcrm.cms.server.wechat.domain.WechatImport;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatImportRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteArticle;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 导入任务的执行器：微信图片先下载并写入本站媒体库，正文转成 Markdown 后调用文章应用服务建草稿。
 * 所有外部 HTTP 都在事务外，文章创建由 ArticleAdministration 自己开事务。
 */
@Component
public class WechatImportProcessor {

	private static final Pattern MARKDOWN_IMAGE = Pattern.compile("!\\[[^\\]]*\\]\\(([^)]+)\\)");
	private static final int MAX_TITLE = 200;
	private static final int MAX_BODY = 100_000;

	private final WechatImportRepository imports;
	private final WechatCredentialPort credentials;
	private final WechatTokenService tokens;
	private final WechatGateway gateway;
	private final WechatSitePort sites;
	private final MediaUploadService mediaUploads;
	private final ArticleAdministration articles;
	private final WechatHtmlToMarkdownPort markdown;
	private final WechatProperties properties;
	private final Clock clock;

	public WechatImportProcessor(WechatImportRepository imports, WechatCredentialPort credentials,
			WechatTokenService tokens, WechatGateway gateway, WechatSitePort sites,
			MediaUploadService mediaUploads, ArticleAdministration articles,
			WechatHtmlToMarkdownPort markdown, WechatProperties properties, Clock clock) {
		this.imports = imports;
		this.credentials = credentials;
		this.tokens = tokens;
		this.gateway = gateway;
		this.sites = sites;
		this.mediaUploads = mediaUploads;
		this.articles = articles;
		this.markdown = markdown;
		this.properties = properties;
		this.clock = clock;
	}

	public long importArticle(WechatSyncJob job) {
		WechatImport record = imports.findByDedupeKey(job.dedupeKey())
				.orElseThrow(() -> new IllegalStateException("import intent disappeared before execution"));
		String siteCode = sites.siteCode(job.siteId())
				.orElseThrow(() -> new IllegalStateException("site disappeared before import"));
		WechatCredential credential = credentials.find(job.siteId())
				.orElseThrow(() -> new IllegalStateException("wechat credential disappeared before import"));
		String token = tokens.token(credential);
		WechatRemoteArticle remote = gateway.getRemoteArticle(token, record.source(), record.sourceId());
		String title = trimmed(remote.title(), MAX_TITLE, "标题");
		String summary = trimmed(remote.digest(), 120, "摘要");
		String body = markdown.toMarkdown(remote.contentHtml());
		if (body.length() > MAX_BODY) {
			throw new IllegalArgumentException("导入正文超过 CMS 上限");
		}
		Map<String, Long> replaced = new LinkedHashMap<>();
		body = localizeImages(body, siteCode, job.createdBy(), replaced);
		Long coverMediaId = localizeCover(remote.coverUrl(), body, siteCode, job.createdBy(), replaced);
		ArticleCommand command = new ArticleCommand(null, title, record.requestedSlug(), record.columnId(),
				record.tagNames(), summary, body, coverMediaId, "FREE", null);
		ArticleSnapshot snapshot = articles.create(siteCode, job.createdBy(), command);
		imports.save(record.complete(snapshot.id(), fingerprint(body), java.time.Instant.now(clock)));
		return snapshot.id();
	}

	private String localizeImages(String body, String siteCode, long actorId, Map<String, Long> replaced) {
		Matcher matcher = MARKDOWN_IMAGE.matcher(body);
		List<String> urls = new ArrayList<>();
		while (matcher.find()) {
			String url = matcher.group(1).strip();
			if (!urls.contains(url)) {
				urls.add(url);
			}
		}
		String result = body;
		int uploaded = 0;
		for (String url : urls) {
			if (uploaded >= properties.maxImageUploads()) {
				break;
			}
			long mediaId = saveImage(url, siteCode, actorId, ++uploaded);
			replaced.put(url, mediaId);
			result = result.replace("](" + url + ")", "](media://" + mediaId + ")");
		}
		return result;
	}

	private Long localizeCover(String coverUrl, String body, String siteCode, long actorId,
			Map<String, Long> replaced) {
		if (coverUrl == null || coverUrl.isBlank()) {
			return null;
		}
		Long existing = replaced.get(coverUrl.strip());
		if (existing != null) {
			return existing;
		}
		return saveImage(coverUrl.strip(), siteCode, actorId, replaced.size() + 1);
	}

	private long saveImage(String url, String siteCode, long actorId, int sequence) {
		byte[] bytes = gateway.downloadImage(url);
		if (bytes.length == 0) {
			throw new IllegalArgumentException("远程图片内容为空");
		}
		String filename = "wechat-import-" + sequence + "." + extensionOf(url);
		MediaAssetView media = mediaUploads.upload(siteCode, actorId, new UploadedFile() {
			@Override
			public String originalFilename() {
				return filename;
			}

			@Override
			public boolean isEmpty() {
				return bytes.length == 0;
			}

			@Override
			public InputStream openStream() {
				return new ByteArrayInputStream(bytes);
			}
		});
		return media.id();
	}

	private static String trimmed(String value, int max, String field) {
		if (value == null) {
			return "";
		}
		String trimmed = value.strip();
		return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
	}

	private static String extensionOf(String url) {
		String lower = url.toLowerCase(Locale.ROOT);
		String path = lower.split("\\?", 2)[0];
		int dot = path.lastIndexOf('.');
		if (dot > 0) {
			String extension = path.substring(dot + 1);
			if (extension.matches("jpg|jpeg|png|gif|webp")) {
				return extension.equals("jpeg") ? "jpg" : extension;
			}
		}
		if (lower.contains("wx_fmt=png")) {
			return "png";
		}
		if (lower.contains("wx_fmt=gif")) {
			return "gif";
		}
		return "jpg";
	}

	private static String fingerprint(String value) {
		try {
			byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
					.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			StringBuilder out = new StringBuilder(digest.length * 2);
			for (byte item : digest) {
				out.append(String.format("%02x", item & 0xFF));
			}
			return out.toString();
		} catch (java.security.NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("SHA-256 unavailable", impossible);
		}
	}
}
