package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.ArticleBodyRenderer;
import cn.tripcrm.cms.server.domain.article.ArticleBodyRewriteRepository;
import org.springframework.stereotype.Service;

/**
 * 一次性全库重渲染（ADR-0003）：把每份 Revision 与每个线上版本的 Markdown 重新渲染并净化，
 * 只写回内容确实变化的 {@code body_html}。
 *
 * <p>三条行为是验收的一部分：
 * <ul>
 *   <li>幂等：同一份 Markdown 连续渲染两次得到相同 HTML，第二次运行不写任何行；</li>
 *   <li>净化白名单收紧后，存量 HTML 里被禁的元素（如 iframe）在重渲染时消失；</li>
 *   <li>{@code media://} 占位保持原样，绝不写成绝对地址（ADR-0005）。</li>
 * </ul>
 *
 * <p>不包大事务：逐批读取、逐行更新，重渲染大库时不会长时间持有连接或锁。
 */
@Service
public class ArticleBodyRerender {

	private static final int BATCH_SIZE = 200;

	private final ArticleBodyRewriteRepository bodies;
	private final ArticleBodyRenderer renderer;

	public ArticleBodyRerender(ArticleBodyRewriteRepository bodies, ArticleBodyRenderer renderer) {
		this.bodies = bodies;
		this.renderer = renderer;
	}

	public RerenderReport rerenderAll() {
		RewriteCounter revisions = rewriteRevisions();
		RewriteCounter published = rewritePublishedVersions();
		return new RerenderReport(revisions.scanned, revisions.updated, published.scanned, published.updated);
	}

	private RewriteCounter rewriteRevisions() {
		RewriteCounter counter = new RewriteCounter();
		long afterId = 0;
		while (true) {
			var batch = bodies.revisionsAfter(afterId, BATCH_SIZE);
			if (batch.isEmpty()) {
				return counter;
			}
			for (ArticleBodyRewriteRepository.StoredBody body : batch) {
				counter.scanned++;
				if (rewrite(body, bodies::updateRevisionHtml)) {
					counter.updated++;
				}
				afterId = body.id();
			}
		}
	}

	private RewriteCounter rewritePublishedVersions() {
		RewriteCounter counter = new RewriteCounter();
		long afterId = 0;
		while (true) {
			var batch = bodies.publishedVersionsAfter(afterId, BATCH_SIZE);
			if (batch.isEmpty()) {
				return counter;
			}
			for (ArticleBodyRewriteRepository.StoredBody body : batch) {
				counter.scanned++;
				if (rewrite(body, bodies::updatePublishedVersionHtml)) {
					counter.updated++;
				}
				afterId = body.id();
			}
		}
	}

	private boolean rewrite(ArticleBodyRewriteRepository.StoredBody body, HtmlWriter writer) {
		String rewritten = renderer.render(body.markdown()).html();
		if (rewritten.equals(body.html())) {
			return false;
		}
		writer.write(body.id(), rewritten);
		return true;
	}

	@FunctionalInterface
	private interface HtmlWriter {
		void write(long id, String html);
	}

	private static final class RewriteCounter {
		private int scanned;
		private int updated;
	}

	/** 本次运行扫描与改写的行数；第二次运行时 updated 应为 0。 */
	public record RerenderReport(int revisionsScanned, int revisionsUpdated,
			int publishedVersionsScanned, int publishedVersionsUpdated) {

		public int totalUpdated() {
			return revisionsUpdated + publishedVersionsUpdated;
		}
	}
}
