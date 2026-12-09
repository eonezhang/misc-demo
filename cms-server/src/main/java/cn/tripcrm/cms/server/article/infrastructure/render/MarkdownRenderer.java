package cn.tripcrm.cms.server.article.infrastructure.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 正文 Markdown → HTML 的写路径渲染器（ADR-0003）。只覆盖编辑实际会用到的语法：
 * 标题、段落、强调、行内代码、围栏代码、引用、有序/无序列表、分隔线、链接与图片，
 * 以及媒体指令块 {@code :::video{id}:::} / {@code :::audio{id}:::}。
 *
 * <p>所有用户文本在生成 HTML 时就被转义；媒体一律写成 {@code media://<id>} 占位，
 * 绝不写绝对地址（ADR-0005）。原始 HTML 原样交给 {@link HtmlSanitizer} 处理。
 */
final class MarkdownRenderer {

	private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.*)$");
	private static final Pattern DIRECTIVE = Pattern.compile("^:::(video|audio)\\{([^}]*)\\}:::$");
	private static final Pattern BULLET = Pattern.compile("^[-*+]\\s+(.*)$");
	private static final Pattern ORDERED = Pattern.compile("^(\\d+)[.)]\\s+(.*)$");
	private static final Pattern HORIZONTAL_RULE = Pattern.compile("^(?:-{3,}|\\*{3,}|_{3,})$");
	private static final Pattern CODE_LANGUAGE = Pattern.compile("[a-z0-9+#-]{1,20}");
	private static final Pattern TABLE_SEPARATOR = Pattern.compile(
			"^\\|?\\s*:?-+:?\\s*(?:\\|\\s*:?-+:?\\s*)*\\|?$");

	String render(String markdown) {
		String normalized = markdown.replace("\r\n", "\n").replace('\r', '\n');
		return blocks(normalized.split("\n", -1));
	}

	private String blocks(String[] lines) {
		StringBuilder out = new StringBuilder();
		int index = 0;
		while (index < lines.length) {
			String line = lines[index];
			if (line.isBlank()) {
				index++;
				continue;
			}
			String directive = directive(line);
			if (directive != null) {
				out.append(directive);
				index++;
				continue;
			}
			if (line.stripLeading().startsWith("```")) {
				index = fencedCode(lines, index, out);
				continue;
			}
			Matcher heading = HEADING.matcher(line.stripLeading());
			if (heading.matches()) {
				int level = heading.group(1).length();
				out.append("<h").append(level).append('>')
						.append(inline(heading.group(2).strip()))
						.append("</h").append(level).append('>');
				index++;
				continue;
			}
			if (HORIZONTAL_RULE.matcher(line.strip()).matches()) {
				out.append("<hr>");
				index++;
				continue;
			}
			if (line.stripLeading().startsWith(">")) {
				index = blockquote(lines, index, out);
				continue;
			}
			if (BULLET.matcher(line.stripLeading()).matches()
					|| ORDERED.matcher(line.stripLeading()).matches()) {
				index = list(lines, index, out);
				continue;
			}
			if (tableStartsAt(lines, index)) {
				index = table(lines, index, out);
				continue;
			}
			index = paragraph(lines, index, out);
		}
		return out.toString();
	}

	private int paragraph(String[] lines, int start, StringBuilder out) {
		StringBuilder paragraph = new StringBuilder();
		int index = start;
		while (index < lines.length && !lines[index].isBlank() && !startsBlock(lines[index])
				&& (index == start || !tableStartsAt(lines, index))) {
			if (!paragraph.isEmpty()) {
				paragraph.append('\n');
			}
			paragraph.append(lines[index].strip());
			index++;
		}
		out.append("<p>").append(inline(paragraph.toString())).append("</p>");
		return index;
	}

	/** 表头行后紧跟分隔行（如 {@code |---|:--:|}），且两行列数相同，才算表格。 */
	private boolean tableStartsAt(String[] lines, int index) {
		if (index + 1 >= lines.length || !lines[index].contains("|")) {
			return false;
		}
		String separator = lines[index + 1].strip();
		return separator.contains("|") && TABLE_SEPARATOR.matcher(separator).matches()
				&& cells(lines[index]).size() == cells(separator).size();
	}

	private int table(String[] lines, int start, StringBuilder out) {
		List<String> aligns = new ArrayList<>();
		for (String cell : cells(lines[start + 1])) {
			boolean left = cell.startsWith(":");
			boolean right = cell.endsWith(":");
			aligns.add(left && right ? "center" : right ? "right" : left ? "left" : null);
		}
		out.append("<table><thead><tr>");
		tableRow(out, "th", cells(lines[start]), aligns);
		out.append("</tr></thead><tbody>");
		int index = start + 2;
		while (index < lines.length && !lines[index].isBlank() && lines[index].contains("|")
				&& !startsBlock(lines[index])) {
			out.append("<tr>");
			tableRow(out, "td", cells(lines[index]), aligns);
			out.append("</tr>");
			index++;
		}
		out.append("</tbody></table>");
		return index;
	}

	// 列数以分隔行为准：多出的单元格丢弃，缺少的补空（同 GFM）。
	private void tableRow(StringBuilder out, String tag, List<String> cells, List<String> aligns) {
		for (int column = 0; column < aligns.size(); column++) {
			String align = aligns.get(column);
			out.append('<').append(tag);
			if (align != null) {
				out.append(" align=\"").append(align).append('"');
			}
			out.append('>').append(column < cells.size() ? inline(cells.get(column)) : "")
					.append("</").append(tag).append('>');
		}
	}

	/** 按未转义的 {@code |} 切分；{@code \|} 原样留给 inline 处理成字面竖线。 */
	private List<String> cells(String line) {
		String row = line.strip();
		if (row.startsWith("|")) {
			row = row.substring(1);
		}
		if (row.endsWith("|") && !row.endsWith("\\|")) {
			row = row.substring(0, row.length() - 1);
		}
		List<String> cells = new ArrayList<>();
		StringBuilder cell = new StringBuilder();
		for (int index = 0; index < row.length(); index++) {
			char current = row.charAt(index);
			if (current == '\\' && index + 1 < row.length()) {
				cell.append(current).append(row.charAt(++index));
			} else if (current == '|') {
				cells.add(cell.toString().strip());
				cell.setLength(0);
			} else {
				cell.append(current);
			}
		}
		cells.add(cell.toString().strip());
		return cells;
	}

	private int fencedCode(String[] lines, int start, StringBuilder out) {
		int index = start + 1;
		StringBuilder code = new StringBuilder();
		while (index < lines.length && !lines[index].stripLeading().startsWith("```")) {
			code.append(lines[index]).append('\n');
			index++;
		}
		if (index < lines.length) {
			index++;
		}
		String info = lines[start].stripLeading().substring(3).strip();
		String language = info.isEmpty() ? "" : info.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
		out.append(CODE_LANGUAGE.matcher(language).matches()
				? "<pre><code class=\"language-" + language + "\">"
				: "<pre><code>");
		out.append(escape(code.toString())).append("</code></pre>");
		return index;
	}

	private int blockquote(String[] lines, int start, StringBuilder out) {
		StringBuilder inner = new StringBuilder();
		int index = start;
		while (index < lines.length && lines[index].stripLeading().startsWith(">")) {
			String stripped = lines[index].stripLeading().substring(1);
			if (stripped.startsWith(" ")) {
				stripped = stripped.substring(1);
			}
			inner.append(stripped).append('\n');
			index++;
		}
		out.append("<blockquote>").append(blocks(inner.toString().split("\n", -1)))
				.append("</blockquote>");
		return index;
	}

	private int list(String[] lines, int start, StringBuilder out) {
		boolean ordered = ORDERED.matcher(lines[start].stripLeading()).matches();
		String tag = ordered ? "ol" : "ul";
		List<String> items = new ArrayList<>();
		int index = start;
		while (index < lines.length) {
			Matcher item = matcherFor(ordered, lines[index]);
			if (item == null) {
				break;
			}
			StringBuilder text = new StringBuilder(item.group(ordered ? 2 : 1));
			index++;
			while (index < lines.length && !lines[index].isBlank() && !startsBlock(lines[index])) {
				text.append(' ').append(lines[index].strip());
				index++;
			}
			items.add(text.toString());
			if (index < lines.length && lines[index].isBlank()
					&& index + 1 < lines.length && matcherFor(ordered, lines[index + 1]) != null) {
				index++;
			}
		}
		out.append('<').append(tag).append('>');
		for (String item : items) {
			out.append("<li>").append(inline(item)).append("</li>");
		}
		out.append("</").append(tag).append('>');
		return index;
	}

	private Matcher matcherFor(boolean ordered, String line) {
		Matcher matcher = (ordered ? ORDERED : BULLET).matcher(line.stripLeading());
		return matcher.matches() ? matcher : null;
	}

	/** 媒体指令块：{@code :::video{123}:::} 或 {@code :::video{123 poster=456}:::}。 */
	private String directive(String line) {
		Matcher matcher = DIRECTIVE.matcher(line.strip());
		if (!matcher.matches()) {
			return null;
		}
		String kind = matcher.group(1);
		Long mediaId = null;
		Long posterId = null;
		for (String token : matcher.group(2).split("[,\\s]+")) {
			if (token.isBlank()) {
				continue;
			}
			String key = "";
			String value = token;
			int equals = token.indexOf('=');
			if (equals >= 0) {
				key = token.substring(0, equals).strip().toLowerCase(Locale.ROOT);
				value = token.substring(equals + 1).strip();
			}
			Long parsed = parsePositiveLong(value);
			if (parsed == null) {
				continue;
			}
			if (key.equals("poster") || key.equals("cover")) {
				posterId = parsed;
			} else if (mediaId == null) {
				mediaId = parsed;
			}
		}
		if (mediaId == null) {
			return null;
		}
		String source = "media://" + mediaId;
		if (kind.equals("audio")) {
			return "<audio controls preload=\"metadata\" src=\"" + source + "\"></audio>";
		}
		String poster = posterId == null ? "" : " poster=\"media://" + posterId + "\"";
		return "<video controls preload=\"metadata\" src=\"" + source + "\"" + poster + "></video>";
	}

	private String inline(String text) {
		StringBuilder out = new StringBuilder();
		int index = 0;
		while (index < text.length()) {
			char current = text.charAt(index);
			if (current == '\\' && index + 1 < text.length()) {
				out.append(escapeChar(text.charAt(index + 1)));
				index += 2;
				continue;
			}
			if (current == '`') {
				int end = text.indexOf('`', index + 1);
				if (end > index) {
					out.append("<code>").append(escape(text.substring(index + 1, end))).append("</code>");
					index = end + 1;
					continue;
				}
			}
			if (current == '!' && index + 1 < text.length() && text.charAt(index + 1) == '[') {
				int consumed = link(text, index, true, out);
				if (consumed > 0) {
					index = consumed;
					continue;
				}
			}
			if (current == '[') {
				int consumed = link(text, index, false, out);
				if (consumed > 0) {
					index = consumed;
					continue;
				}
			}
			if (text.startsWith("**", index) || text.startsWith("__", index)) {
				String marker = text.substring(index, index + 2);
				int end = text.indexOf(marker, index + 2);
				if (end > index) {
					out.append("<strong>").append(inline(text.substring(index + 2, end))).append("</strong>");
					index = end + 2;
					continue;
				}
			}
			if (text.startsWith("~~", index)) {
				int end = text.indexOf("~~", index + 2);
				if (end > index) {
					out.append("<del>").append(inline(text.substring(index + 2, end))).append("</del>");
					index = end + 2;
					continue;
				}
			}
			if (current == '*' || current == '_') {
				int end = text.indexOf(current, index + 1);
				if (end > index) {
					out.append("<em>").append(inline(text.substring(index + 1, end))).append("</em>");
					index = end + 1;
					continue;
				}
			}
			if (current == '<' && looksLikeTag(text, index)) {
				// 与净化器同一套边界规则：引号内的 > 不结束标签，否则标签会被拦腰截断。
				int end = HtmlSanitizer.tagEnd(text, index + 1);
				if (end > index) {
					out.append(text, index, end + 1);
					index = end + 1;
					continue;
				}
			}
			if (current == ' ' && index + 2 < text.length()
					&& text.charAt(index + 1) == ' ' && text.charAt(index + 2) == '\n') {
				out.append("<br>\n");
				index += 3;
				continue;
			}
			out.append(current == '\n' ? "\n" : escapeChar(current));
			index++;
		}
		return out.toString();
	}

	private int link(String text, int start, boolean image, StringBuilder out) {
		int labelStart = image ? start + 2 : start + 1;
		int labelEnd = text.indexOf(']', labelStart);
		if (labelEnd < 0 || labelEnd + 1 >= text.length() || text.charAt(labelEnd + 1) != '(') {
			return -1;
		}
		int urlEnd = text.indexOf(')', labelEnd + 2);
		if (urlEnd < 0) {
			return -1;
		}
		String label = text.substring(labelStart, labelEnd);
		String url = text.substring(labelEnd + 2, urlEnd).strip();
		if (image) {
			out.append("<img src=\"").append(HtmlSanitizer.escapeAttribute(url)).append("\" alt=\"")
					.append(HtmlSanitizer.escapeAttribute(label)).append("\">");
		} else {
			out.append("<a href=\"").append(HtmlSanitizer.escapeAttribute(url)).append("\">")
					.append(inline(label)).append("</a>");
		}
		return urlEnd + 1;
	}

	private boolean startsBlock(String line) {
		String stripped = line.stripLeading();
		return stripped.startsWith("```")
				|| stripped.startsWith(">")
				|| HEADING.matcher(stripped).matches()
				|| HORIZONTAL_RULE.matcher(line.strip()).matches()
				|| DIRECTIVE.matcher(line.strip()).matches()
				|| BULLET.matcher(stripped).matches()
				|| ORDERED.matcher(stripped).matches();
	}

	private boolean looksLikeTag(String text, int opening) {
		int cursor = opening + 1;
		if (cursor < text.length() && text.charAt(cursor) == '/') {
			cursor++;
		}
		return cursor < text.length() && Character.isLetter(text.charAt(cursor));
	}

	private static Long parsePositiveLong(String value) {
		try {
			long parsed = Long.parseLong(value);
			return parsed > 0 ? parsed : null;
		} catch (NumberFormatException notANumber) {
			return null;
		}
	}

	private static String escape(String text) {
		StringBuilder escaped = new StringBuilder(text.length());
		for (int index = 0; index < text.length(); index++) {
			escaped.append(escapeChar(text.charAt(index)));
		}
		return escaped.toString();
	}

	private static String escapeChar(char value) {
		return switch (value) {
			case '&' -> "&amp;";
			case '<' -> "&lt;";
			case '>' -> "&gt;";
			case '"' -> "&quot;";
			default -> String.valueOf(value);
		};
	}

}
