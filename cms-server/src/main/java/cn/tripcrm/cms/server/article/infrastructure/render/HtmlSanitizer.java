package cn.tripcrm.cms.server.article.infrastructure.render;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 正文净化器：白名单之外的元素一律剥离，{@code on*} 事件属性与 {@code style} 从不保留。
 *
 * <p>渲染器已经把自己生成的文本做过转义；这里处理的是"作者手写的原始 HTML"。
 * 解析按标签逐个进行并重建，而不是把原字符串"过滤一下"就放行——只有被白名单承认的
 * 标签名与属性才会出现在输出里，属性值重新转义，URL 协议只允许 http/https/mailto/tel/media。
 * script/style/iframe 连同内容整段丢弃。
 */
final class HtmlSanitizer {

	private static final Set<String> CONTENT_DROPPED_TAGS = Set.of(
			"script", "style", "iframe", "object", "embed", "noscript", "template", "svg", "math",
			"frame", "frameset", "applet", "form", "input", "textarea", "select", "button");

	private static final Map<String, Set<String>> ALLOWED_ATTRIBUTES = allowedAttributes();
	private static final Set<String> BOOLEAN_ATTRIBUTES = Set.of(
			"controls", "playsinline", "muted", "loop", "autoplay");
	private static final Set<String> URL_ATTRIBUTES = Set.of("href", "src", "poster");
	private static final Pattern CODE_LANGUAGE_CLASS = Pattern.compile("language-[a-z0-9+#-]{1,20}");

	private static final Pattern TAG_NAME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9-]*");
	private static final Pattern ATTRIBUTE = Pattern.compile(
			"([a-zA-Z_:][-a-zA-Z0-9_:.]*)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+)))?");

	private static Map<String, Set<String>> allowedAttributes() {
		Map<String, Set<String>> allowed = new HashMap<>();
		set(allowed, "p", "br", "h1", "h2", "h3", "h4", "h5", "h6", "strong", "b", "em", "i",
				"del", "s", "pre", "blockquote", "ul", "ol", "li", "hr", "figure",
				"figcaption", "table", "thead", "tbody", "tr");
		allowed.put("code", Set.of("class"));
		allowed.put("a", Set.of("href", "title"));
		allowed.put("img", Set.of("src", "alt", "title", "width", "height"));
		allowed.put("video", Set.of("src", "poster", "controls", "width", "height", "preload",
				"playsinline", "muted", "loop"));
		allowed.put("audio", Set.of("src", "controls", "preload", "loop"));
		allowed.put("source", Set.of("src", "type"));
		allowed.put("th", Set.of("colspan", "rowspan", "align"));
		allowed.put("td", Set.of("colspan", "rowspan", "align"));
		return Map.copyOf(allowed);
	}

	private static void set(Map<String, Set<String>> allowed, String... tags) {
		for (String tag : tags) {
			allowed.put(tag, Set.of());
		}
	}

	String sanitize(String html) {
		StringBuilder out = new StringBuilder(html.length());
		// 大小写不敏感的丢弃定位共用这一份 lowercase 副本，不在循环里反复复制全文。
		String lowercase = html.toLowerCase(Locale.ROOT);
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
			int closing = tagEnd(html, opening + 1);
			if (closing < 0) {
				out.append("&lt;");
				index = opening + 1;
				continue;
			}
			String raw = html.substring(opening + 1, closing);
			boolean closingTag = raw.startsWith("/");
			String body = closingTag ? raw.substring(1).stripLeading() : raw;
			Matcher nameMatcher = TAG_NAME.matcher(body);
			if (!nameMatcher.find()) {
				out.append("&lt;");
				index = opening + 1;
				continue;
			}
			String name = nameMatcher.group().toLowerCase(Locale.ROOT);
			if (!ALLOWED_ATTRIBUTES.containsKey(name)) {
				index = skipUnwanted(html, lowercase, name, closingTag, closing);
				continue;
			}
			if (closingTag) {
				out.append("</").append(name).append('>');
				index = closing + 1;
				continue;
			}
			String attributeSource = body.substring(nameMatcher.end());
			out.append('<').append(name);
			appendAttributes(out, name, attributeSource);
			out.append('>');
			index = closing + 1;
		}
		return out.toString();
	}

	/** 不在白名单：script/style/iframe 这类整段丢弃内容，其余只丢标签本身。 */
	private int skipUnwanted(String html, String lowercase, String name, boolean closingTag, int closing) {
		if (closingTag || !CONTENT_DROPPED_TAGS.contains(name)) {
			return closing + 1;
		}
		String terminator = "</" + name;
		int end = lowercase.indexOf(terminator, closing + 1);
		if (end < 0) {
			return html.length();
		}
		int endOfTag = html.indexOf('>', end);
		return endOfTag < 0 ? html.length() : endOfTag + 1;
	}

	/** 浏览器规则：引号内的 '>' 不结束标签；引号只在属性值位置（前面有 '='）才生效，
	 * 否则文本里的撇号会把后续标签当属性值吞掉。两种误判都会把活标签原样放行。 */
	static int tagEnd(String html, int from) {
		char quote = 0;
		boolean afterEquals = false;
		for (int i = from; i < html.length(); i++) {
			char c = html.charAt(i);
			if (quote != 0) {
				if (c == quote) {
					quote = 0;
					afterEquals = false;
				}
			} else if ((c == '"' || c == '\'') && afterEquals) {
				quote = c;
			} else if (c == '>') {
				return i;
			} else if (c == '=') {
				afterEquals = true;
			} else if (!Character.isWhitespace(c)) {
				afterEquals = false;
			}
		}
		return -1;
	}

	private void appendAttributes(StringBuilder out, String tag, String source) {
		Set<String> allowed = ALLOWED_ATTRIBUTES.get(tag);
		Map<String, String> attributes = new LinkedHashMap<>();
		Matcher matcher = ATTRIBUTE.matcher(source);
		while (matcher.find()) {
			String name = matcher.group(1).toLowerCase(Locale.ROOT);
			if (name.startsWith("on") || !allowed.contains(name)) {
				continue;
			}
			attributes.putIfAbsent(name, attributeValue(matcher));
		}
		attributes.forEach((name, value) -> {
			if (value == null) {
				if (BOOLEAN_ATTRIBUTES.contains(name)) {
					out.append(' ').append(name);
				}
				return;
			}
			String decoded = unescape(value).strip();
			if (URL_ATTRIBUTES.contains(name) && !safeUrl(decoded)) {
				return;
			}
			if (name.equals("class") && !CODE_LANGUAGE_CLASS.matcher(decoded).matches()) {
				return;
			}
			if (name.equals("align") && !Set.of("left", "center", "right").contains(decoded)) {
				return;
			}
			out.append(' ').append(name).append("=\"").append(escapeAttribute(decoded)).append('"');
		});
	}

	private static String attributeValue(Matcher matcher) {
		if (matcher.group(2) != null) {
			return matcher.group(2);
		}
		if (matcher.group(3) != null) {
			return matcher.group(3);
		}
		return matcher.group(4);
	}

	/** 协议白名单：媒体占位、http(s)、mailto/tel 与相对地址；javascript/data/vbscript 一律拒绝。 */
	private static boolean safeUrl(String value) {
		String compact = value.replaceAll("[\\p{Cntrl}\\s]", "").toLowerCase(Locale.ROOT);
		return !compact.startsWith("javascript:")
				&& !compact.startsWith("vbscript:")
				&& !compact.startsWith("data:")
				&& !compact.startsWith("file:");
	}

	static String escapeAttribute(String value) {
		return value.replace("&", "&amp;")
				.replace("<", "&lt;")
				.replace(">", "&gt;")
				.replace("\"", "&quot;");
	}

	private static String unescape(String value) {
		return value.replace("&lt;", "<")
				.replace("&gt;", ">")
				.replace("&quot;", "\"")
				.replace("&#39;", "'")
				.replace("&#x27;", "'")
				.replace("&amp;", "&");
	}
}
