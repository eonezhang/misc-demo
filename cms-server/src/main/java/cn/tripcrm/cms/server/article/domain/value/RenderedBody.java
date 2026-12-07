package cn.tripcrm.cms.server.article.domain.value;

import java.util.Set;

/** 渲染产物：净化后的 HTML 与其中引用的媒体 id（用于保存草稿时的存在性警告、提审时的硬校验）。 */
public record RenderedBody(String html, Set<Long> mediaIds) {

	public RenderedBody {
		html = html == null ? "" : html;
		mediaIds = mediaIds == null ? Set.of() : Set.copyOf(mediaIds);
	}
}
