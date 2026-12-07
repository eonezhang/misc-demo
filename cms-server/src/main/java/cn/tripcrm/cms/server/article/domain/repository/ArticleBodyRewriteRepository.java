package cn.tripcrm.cms.server.article.domain.repository;

import java.util.List;

/**
 * 出站端口：一次性全库重渲染任务（ADR-0003）专用的正文读写。
 *
 * <p>它刻意不进入 {@link ArticleRepository}：重渲染只改 {@code body_html}，不推进任何版本、
 * 不改变审核状态与线上事实，也不产生审核留痕。按 id 游标分批读取，避免把全库正文一次装进内存。
 */
public interface ArticleBodyRewriteRepository {

	/** 按 id 升序取下一批编辑中内容；{@code afterId} 为上一批最后一行的 id（首批传 0）。 */
	List<StoredBody> revisionsAfter(long afterId, int limit);

	/** 按 id 升序取下一批线上版本（含历史快照）；{@code afterId} 为上一批最后一行的 id。 */
	List<StoredBody> publishedVersionsAfter(long afterId, int limit);

	/**
	 * 只在 Markdown 仍是渲染时那一份时才写回 HTML：并发编辑保存了新 Markdown 时放弃本次写回，
	 * 不让旧渲染结果覆盖新正文。返回是否真的写入。
	 */
	boolean updateRevisionHtml(long id, String markdown, String html);

	/** 同 {@link #updateRevisionHtml}；线上版本通常已冻结，但仍用同一条件兜住并发发布。 */
	boolean updatePublishedVersionHtml(long id, String markdown, String html);

	/** 一行存量正文：Markdown 是重渲染的唯一输入，html 仅用于判断是否需要写回（幂等）。 */
	record StoredBody(long id, String markdown, String html) {
	}
}
