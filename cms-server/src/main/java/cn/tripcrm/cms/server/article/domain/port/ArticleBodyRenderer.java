package cn.tripcrm.cms.server.article.domain.port;

import cn.tripcrm.cms.server.article.domain.value.RenderedBody;
import java.util.Set;

/**
 * 出站端口：把正文 Markdown 渲染并净化为可直接下发的 HTML（ADR-0003）。
 * 写路径调用它并把 Markdown 与 HTML 一起入库；读路径只做 media:// 占位替换，不再渲染。
 */
public interface ArticleBodyRenderer {

	RenderedBody render(String markdown);

	/**
	 * 从已保存的净化 HTML 里取出正文引用的媒体 id（只看 src/poster 属性）。
	 * 提审时校验这些媒体仍然存在且属于本站，因此不需要也不会重新渲染。
	 */
	Set<Long> mediaIdsIn(String html);
}
