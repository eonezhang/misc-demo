package cn.tripcrm.cms.server.wechat.infrastructure.render;

import cn.tripcrm.cms.server.wechat.application.port.WechatContentAdapterPort;
import cn.tripcrm.cms.server.wechat.domain.value.WechatAdaptedContent;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import cn.tripcrm.cms.server.wechat.domain.value.WechatContentIssue;
import cn.tripcrm.cms.server.wechat.domain.value.WechatImageSlot;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CMS HTML → 公众号 HTML 的本地适配器。只保留微信可靠支持的标签与属性，
 * 正文图片换成一次性令牌（由执行器上传后替换），外链降级为纯文本并给出提示。
 * 这里不访问网络，也不读文件字节。
 */
@Component
public class WechatContentAdapter implements WechatContentAdapterPort {

	private static final int MAX_TITLE = 64;
	private static final int MAX_DIGEST = 120;
	private static final int MAX_AUTHOR = 8;
	private static final int MAX_HTML_BYTES = 1_000_000;

	private static final Set<String> KEPT_TAGS = Set.of(
			"p", "br", "h1", "h2", "h3", "h4", "h5", "h6", "strong", "b", "em", "i",
			"del", "s", "pre", "blockquote", "ul", "ol", "li", "hr", "code", "a", "img",
			"figure", "figcaption", "table", "thead", "tbody", "tr", "th", "td");
	private static final Set<String> DROPPED_WITH_CONTENT = Set.of(
			"script", "style", "iframe", "object", "embed", "noscript", "template", "svg",
			"math", "form", "input", "textarea", "select", "button", "video", "audio");
	private static final Pattern TAG_NAME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9-]*");
	private static final Pattern ATTRIBUTE = Pattern.compile(
			"([a-zA-Z_:][-a-zA-Z0-9_:.]*)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+)))?");
	private static final Pattern MEDIA_SOURCE = Pattern.compile("^media://(\\d+)$");

	@Override
	public WechatAdaptedContent adapt(WechatArticleSource source, String author, String baseUrl) {
		List<WechatContentIssue> issues = new ArrayList<>();
		String title = truncate(source.title(), MAX_TITLE, "title", "WECHAT_TITLE_TRUNCATED", issues);
		String digest = truncate(source.summary(), MAX_DIGEST, "digest", "WECHAT_DIGEST_TRUNCATED", issues);
		String safeAuthor = truncate(author, MAX_AUTHOR, "author", "WECHAT_AUTHOR_TRUNCATED", issues);
		String tokenPrefix = "cmswx-" + UUID.randomUUID().toString().replace("-", "") + "-";
		RenderResult rendered = render(source.bodyHtml() == null ? "" : source.bodyHtml(), tokenPrefix,
				baseUrl, issues);
		String html = "<section style=\"font-size:16px;line-height:1.8;\">" + rendered.html()
				+ "</section>";
		if (html.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_HTML_BYTES) {
			issues.add(new WechatContentIssue("WECHAT_CONTENT_INVALID", "正文超过公众号体积上限",
					"body", true));
		}
		return new WechatAdaptedContent(title, safeAuthor, digest, html, rendered.images(), List.copyOf(issues));
	}

	private static String truncate(String value, int max, String field, String code,
			List<WechatContentIssue> issues) {
		if (value == null) {
			return "";
		}
		String trimmed = value.strip();
		if (trimmed.length() <= max) {
			return trimmed;
		}
		issues.add(new WechatContentIssue(code, "内容超过公众号上限，已截断", field, false));
		return trimmed.substring(0, max);
	}

	private static RenderResult render(String html, String tokenPrefix, String baseUrl,
			List<WechatContentIssue> issues) {
		StringBuilder out = new StringBuilder(html.length());
		Map<Long, WechatImageSlot> images = new LinkedHashMap<>();
		int index = 0;
		while (index < html.length()) {
			int opening = html.indexOf('<', index);
			if (opening < 0) {
				out.append(html, index, html.length());
				break;
			}
			out.append(html, index, opening);
			if (html.startsWith("<!--", opening)) {
				int end = html.indexOf("-->", opening + 4);
				index = end < 0 ? html.length() : end + 3;
				continue;
			}
			if (html.startsWith("<!", opening) || html.startsWith("<?", opening)) {
				int end = html.indexOf('>', opening + 2);
				index = end < 0 ? html.length() : end + 1;
				continue;
			}
			int closing = html.indexOf('>', opening + 1);
			if (closing < 0) {
				out.append("&lt;");
				index = opening + 1;
				continue;
			}
			String raw = html.substring(opening + 1, closing);
			boolean endTag = raw.startsWith("/");
			String body = endTag ? raw.substring(1).stripLeading() : raw.stripLeading();
			Matcher nameMatcher = TAG_NAME.matcher(body);
			if (!nameMatcher.find()) {
				out.append("&lt;");
				index = opening + 1;
				continue;
			}
			String name = nameMatcher.group().toLowerCase(Locale.ROOT);
			if (DROPPED_WITH_CONTENT.contains(name)) {
				index = skipDropped(html, name, closing);
				continue;
			}
			if (!KEPT_TAGS.contains(name)) {
				index = closing + 1;
				continue;
			}
			Map<String, String> attributes = attributes(body.substring(nameMatcher.end()));
			if (endTag) {
				out.append("</").append(name).append('>');
			} else if ("img".equals(name)) {
				appendImage(out, attributes, tokenPrefix, images, issues);
			} else if ("a".equals(name)) {
				appendAnchor(out, attributes, baseUrl, issues);
			} else {
				out.append('<').append(name).append('>');
			}
			index = closing + 1;
		}
		return new RenderResult(out.toString(), List.copyOf(images.values()));
	}

	private static void appendImage(StringBuilder out, Map<String, String> attributes, String tokenPrefix,
			Map<Long, WechatImageSlot> images, List<WechatContentIssue> issues) {
		String src = attributes.get("src");
		Matcher media = src == null ? null : MEDIA_SOURCE.matcher(src.strip());
		if (media != null && media.matches()) {
			long mediaId = Long.parseLong(media.group(1));
			String placeholder = "{{" + tokenPrefix + mediaId + "}}";
			images.putIfAbsent(mediaId, new WechatImageSlot(mediaId, placeholder));
			out.append("<img src=\"").append(placeholder).append("\"");
			appendAlt(out, attributes.get("alt"));
			out.append('>');
			return;
		}
		if (src != null && (src.startsWith("http://") || src.startsWith("https://"))) {
			issues.add(new WechatContentIssue("EXTERNAL_IMAGE_REMOVED",
					"正文外链图片已移除，请改用站内媒体库", "body", false));
		}
	}

	private static void appendAnchor(StringBuilder out, Map<String, String> attributes, String baseUrl,
			List<WechatContentIssue> issues) {
		String href = attributes.get("href");
		boolean external = href != null && (href.startsWith("http://") || href.startsWith("https://"))
				&& (baseUrl == null || !href.startsWith(baseUrl));
		if (external) {
			issues.add(new WechatContentIssue("EXTERNAL_LINK_FLATTENED",
					"正文外链在公众号内不可点击，已转为纯文本", "body", false));
			out.append("<a>");
			return;
		}
		out.append("<a");
		if (href != null && (href.startsWith("https://") || href.startsWith("/"))) {
			out.append(" href=\"").append(escape(href)).append('"');
		}
		out.append('>');
	}

	private static void appendAlt(StringBuilder out, String alt) {
		if (alt != null && !alt.isBlank()) {
			out.append(" alt=\"").append(escape(alt)).append('"');
		}
	}

	private static Map<String, String> attributes(String raw) {
		Map<String, String> result = new LinkedHashMap<>();
		Matcher matcher = ATTRIBUTE.matcher(raw);
		while (matcher.find()) {
			String key = matcher.group(1).toLowerCase(Locale.ROOT);
			if (result.containsKey(key)) {
				continue;
			}
			String value = matcher.group(2) != null ? matcher.group(2)
					: matcher.group(3) != null ? matcher.group(3) : matcher.group(4);
			result.put(key, value == null ? "" : value);
		}
		return result;
	}

	private static int skipDropped(String html, String name, int closing) {
		String endTag = "</" + name + ">";
		int end = html.toLowerCase(Locale.ROOT).indexOf(endTag, closing + 1);
		return end < 0 ? html.length() : end + endTag.length();
	}

	private static String escape(String value) {
		return value.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;");
	}

	private record RenderResult(String html, List<WechatImageSlot> images) {
	}
}
