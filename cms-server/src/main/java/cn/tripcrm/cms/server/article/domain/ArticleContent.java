package cn.tripcrm.cms.server.article.domain;

/**
 * 一份可编辑内容的完整快照：标题、摘要、Markdown 与渲染后的 HTML、封面、访问策略与 SEO。
 * Markdown 与 HTML 由写路径一起产生、一起入库（ADR-0003），因此这里两者必须同时给定。
 */
public record ArticleContent(String title, String summary, String bodyMarkdown, String bodyHtml,
		Long coverMediaId, AccessPolicy accessPolicy, SeoMetadata seo) {

	public static final int MAX_TITLE_LENGTH = 200;
	public static final int MAX_BODY_LENGTH = 100000;

	public ArticleContent {
		title = requireTitle(title);
		summary = summary == null ? "" : summary;
		bodyMarkdown = bodyMarkdown == null ? "" : bodyMarkdown;
		bodyHtml = bodyHtml == null ? "" : bodyHtml;
		accessPolicy = accessPolicy == null ? AccessPolicy.FREE : accessPolicy;
		seo = seo == null ? SeoMetadata.empty() : seo;
		if (bodyMarkdown.length() > MAX_BODY_LENGTH) {
			throw new ArticleDomainException.InvalidData("bodyMarkdown", "BODY_TOO_LONG");
		}
		if (!isPlainText(summary)) {
			throw new ArticleDomainException.InvalidData("summary", "SUMMARY_NOT_PLAIN_TEXT");
		}
	}

	private static String requireTitle(String title) {
		if (title == null || title.isBlank()) {
			throw new ArticleDomainException.InvalidData("title", "TITLE_REQUIRED");
		}
		String trimmed = title.strip();
		if (trimmed.length() > MAX_TITLE_LENGTH) {
			throw new ArticleDomainException.InvalidData("title", "TITLE_TOO_LONG");
		}
		return trimmed;
	}

	/** 摘要独立于正文、永远对所有人可见；它是纯文本，不接受 HTML 标记。 */
	private static boolean isPlainText(String summary) {
		return !summary.matches("(?s).*<[/!a-zA-Z][^>]*>.*");
	}
}
