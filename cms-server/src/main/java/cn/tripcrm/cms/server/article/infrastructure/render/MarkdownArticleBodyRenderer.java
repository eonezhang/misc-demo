package cn.tripcrm.cms.server.article.infrastructure.render;

import cn.tripcrm.cms.server.article.domain.port.ArticleBodyRenderer;
import cn.tripcrm.cms.server.article.domain.value.RenderedBody;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 写路径的正文渲染与净化（ADR-0003）：Markdown 与净化后的 HTML 一起入库，
 * 媒体一律保留 {@code media://<id>} 占位，绝不写任何绝对地址。
 * 被引用到的媒体 id 从最终 HTML 里提取，供保存草稿时的存在性警告使用。
 */
@Component
public class MarkdownArticleBodyRenderer implements ArticleBodyRenderer {

	/** 只从 src/poster 属性里取引用：正文里提到 media://123 的字面量不算一次引用。 */
	private static final Pattern MEDIA_PLACEHOLDER =
			Pattern.compile("(?:src|poster)\\s*=\\s*\"media://(\\d+)\"");

	private final MarkdownRenderer markdown = new MarkdownRenderer();
	private final HtmlSanitizer sanitizer = new HtmlSanitizer();

	@Override
	public RenderedBody render(String markdownText) {
		String source = markdownText == null ? "" : markdownText;
		String html = sanitizer.sanitize(markdown.render(source));
		return new RenderedBody(html, mediaIdsIn(html));
	}

	@Override
	public Set<Long> mediaIdsIn(String html) {
		Set<Long> mediaIds = new LinkedHashSet<>();
		Matcher matcher = MEDIA_PLACEHOLDER.matcher(html == null ? "" : html);
		while (matcher.find()) {
			mediaIds.add(Long.parseLong(matcher.group(1)));
		}
		return mediaIds;
	}
}
