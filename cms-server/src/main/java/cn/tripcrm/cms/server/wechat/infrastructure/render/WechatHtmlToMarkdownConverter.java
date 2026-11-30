package cn.tripcrm.cms.server.wechat.infrastructure.render;

import cn.tripcrm.cms.server.wechat.application.port.WechatHtmlToMarkdownPort;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 公众号正文 HTML → 受限 Markdown。只输出 CMS 写路径支持的语法；
 * 脚本、样式、复杂容器与不安全属性一律丢弃，文本按 Markdown 规则转义。
 * 图片仍保留微信图床 URL，由导入处理器下载本地化后替换为 media:// 占位。
 */
@Component
public class WechatHtmlToMarkdownConverter implements WechatHtmlToMarkdownPort {

	private static final Set<String> SKIP_WITH_CONTENT = Set.of(
			"script", "style", "iframe", "object", "embed", "noscript", "template", "svg",
			"math", "form", "input", "textarea", "select", "button");
	private static final Pattern TAG_NAME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9-]*");
	private static final Pattern ATTRIBUTE = Pattern.compile(
			"([a-zA-Z_:][-a-zA-Z0-9_:.]*)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+)))?");
	private static final Pattern HEADING = Pattern.compile("^h([1-6])$");

	@Override
	public String toMarkdown(String html) {
		if (html == null || html.isBlank()) {
			return "";
		}
		Renderer renderer = new Renderer();
		renderer.render(html);
		return renderer.finish();
	}

	private static final class Renderer {

		private final StringBuilder out = new StringBuilder();
		private final Deque<String> hrefs = new ArrayDeque<>();
		private boolean inPre;
		private boolean orderedList;
		private int listIndex;
		private boolean inList;
		private boolean inQuote;

		void render(String html) {
			int index = 0;
			while (index < html.length()) {
				int opening = html.indexOf('<', index);
				if (opening < 0) {
					appendText(html.substring(index));
					break;
				}
				appendText(html.substring(index, opening));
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
					appendText("<");
					index = opening + 1;
					continue;
				}
				String raw = html.substring(opening + 1, closing);
				boolean endTag = raw.startsWith("/");
				String body = endTag ? raw.substring(1).stripLeading() : raw.stripLeading();
				Matcher nameMatcher = TAG_NAME.matcher(body);
				if (!nameMatcher.find()) {
					appendText("<");
					index = opening + 1;
					continue;
				}
				String name = nameMatcher.group().toLowerCase(Locale.ROOT);
				Map<String, String> attributes = attributes(body.substring(nameMatcher.end()));
				if (SKIP_WITH_CONTENT.contains(name)) {
					index = skipContent(html, name, closing);
					continue;
				}
				if (endTag) {
					close(name);
				} else {
					open(name, attributes);
				}
				index = closing + 1;
			}
		}

		private void open(String name, Map<String, String> attributes) {
			Matcher heading = HEADING.matcher(name);
			if (heading.matches()) {
				blankLine();
				out.append("#".repeat(Integer.parseInt(heading.group(1)))).append(' ');
				return;
			}
			switch (name) {
				case "br" -> out.append('\n');
				case "p", "div", "section", "article", "header", "footer" -> blankLine();
				case "strong", "b" -> out.append("**");
				case "em", "i" -> out.append('*');
				case "del", "s" -> out.append("~~");
				case "pre" -> {
					blankLine();
					out.append("```\n");
					inPre = true;
				}
				case "code" -> {
					if (!inPre) {
						out.append('`');
					}
				}
				case "blockquote" -> {
					blankLine();
					inQuote = true;
				}
				case "ul", "ol" -> {
					blankLine();
					inList = true;
					orderedList = "ol".equals(name);
					listIndex = 0;
				}
				case "li" -> {
					newLine();
					if (inQuote) {
						out.append("> ");
					}
					out.append(orderedList ? ++listIndex + ". " : "- ");
				}
				case "img" -> {
					String url = firstNonBlank(attributes.get("data-src"), attributes.get("src"));
					if (!url.isBlank()) {
						blankLine();
						out.append("![").append(escape(attributes.getOrDefault("alt", "")))
								.append("](").append(url.trim()).append(')');
						blankLine();
					}
				}
				case "a" -> {
					String href = firstNonBlank(attributes.get("href"), "");
					hrefs.push(href);
					out.append('[');
				}
				case "hr" -> {
					blankLine();
					out.append("---");
					blankLine();
				}
				default -> {
					// 其它标签只作为结构容器：换行，不输出标记。
					if (!inPre && ("table".equals(name) || "tr".equals(name))) {
						newLine();
					}
				}
			}
		}

		private void close(String name) {
			if (HEADING.matcher(name).matches() || name.equals("p") || name.equals("div")
					|| name.equals("section") || name.equals("article") || name.equals("header")
					|| name.equals("footer") || name.equals("blockquote") || name.equals("ul")
					|| name.equals("ol")) {
				if (name.equals("blockquote")) {
					inQuote = false;
				}
				if (name.equals("ul") || name.equals("ol")) {
					inList = false;
				}
				blankLine();
				return;
			}
			switch (name) {
				case "strong", "b" -> out.append("**");
				case "em", "i" -> out.append('*');
				case "del", "s" -> out.append("~~");
				case "code" -> {
					if (!inPre) {
						out.append('`');
					}
				}
				case "pre" -> {
					out.append("\n```");
					inPre = false;
					blankLine();
				}
				case "a" -> {
					String href = hrefs.isEmpty() ? "" : hrefs.pop();
					out.append(']');
					if (href.startsWith("http://") || href.startsWith("https://")) {
						out.append('(').append(href).append(')');
					}
				}
				default -> {
				}
			}
		}

		private void appendText(String text) {
			if (text.isEmpty()) {
				return;
			}
			if (inPre) {
				out.append(text);
				return;
			}
			String stripped = text.strip();
			if (stripped.isEmpty()) {
				if (out.length() > 0 && !out.toString().endsWith("\n")) {
					out.append(' ');
				}
				return;
			}
			if (inQuote && (out.length() == 0 || out.charAt(out.length() - 1) == '\n')) {
				out.append("> ");
			}
			out.append(escape(stripped));
		}

		String finish() {
			String value = out.toString()
					.replaceAll("[ \\t]+\\n", "\n")
					.replaceAll("\\n{3,}", "\n\n")
					.strip();
			return value;
		}

		private void newLine() {
			if (out.length() > 0 && !out.toString().endsWith("\n")) {
				out.append('\n');
			}
		}

		private void blankLine() {
			newLine();
			if (out.length() > 0 && !out.toString().endsWith("\n\n")) {
				out.append('\n');
			}
		}

		private static int skipContent(String html, String name, int closing) {
			String endTag = "</" + name + ">";
			int end = html.toLowerCase(Locale.ROOT).indexOf(endTag, closing + 1);
			return end < 0 ? html.length() : end + endTag.length();
		}

		private static String firstNonBlank(String first, String second) {
			return first != null && !first.isBlank() ? first : second == null ? "" : second;
		}

		private static String escape(String text) {
			return text.replace("\\", "\\\\")
					.replace("`", "\\`")
					.replace("*", "\\*")
					.replace("_", "\\_")
					.replace("[", "\\[")
					.replace("]", "\\]");
		}

		private static Map<String, String> attributes(String raw) {
			Map<String, String> result = new java.util.LinkedHashMap<>();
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
	}
}
