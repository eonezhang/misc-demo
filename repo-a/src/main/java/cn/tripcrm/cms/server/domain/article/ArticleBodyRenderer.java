package cn.tripcrm.cms.server.domain.article;

/**
 * 出站端口：把正文 Markdown 渲染并净化为可直接下发的 HTML（ADR-0003）。
 * 写路径调用它并把 Markdown 与 HTML 一起入库；读路径只做 media:// 占位替换，不再渲染。
 */
public interface ArticleBodyRenderer {

	RenderedBody render(String markdown);
}
