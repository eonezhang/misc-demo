package cn.tripcrm.cms.server.article.domain.value;

/** 渲染产物：净化后的 HTML。媒体引用由 {@code mediaIdsIn} 按需提取，不随渲染附带。 */
public record RenderedBody(String html) {

	public RenderedBody {
		html = html == null ? "" : html;
	}
}
