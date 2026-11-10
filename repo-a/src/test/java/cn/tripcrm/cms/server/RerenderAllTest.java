package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.article.application.ArticleBodyRerender;
import cn.tripcrm.cms.server.article.infrastructure.startup.RerenderAllRunner;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 15：全库重渲染（ADR-0003）。
 *
 * <p>这个能力刻意没有 HTTP 接口，因此断言落在"运行一次任务后库里的两处正文变了什么"上：
 * 存量 HTML 里的 iframe/script 被当前白名单清掉、{@code media://} 占位原样保留、
 * 连续运行第二次不再写入。启动参数的接线另用一次嵌套启动验证。
 */
class RerenderAllTest extends HttpApiSeamTest {

	private static final String SITE = "rerender-legacy";

	@Autowired
	private ArticleBodyRerender rerender;

	// @AfterEach
	void removeFixtures() {
		jdbc.update("delete from published_version where site_id in"
				+ " (select id from site where site_code like 'rerender-%')");
		jdbc.update("delete from article_revision where site_id in"
				+ " (select id from site where site_code like 'rerender-%')");
		jdbc.update("delete from article_tag where site_id in"
				+ " (select id from site where site_code like 'rerender-%')");
		jdbc.update("delete from article where site_id in"
				+ " (select id from site where site_code like 'rerender-%')");
		jdbc.update("delete from site_column where site_id in"
				+ " (select id from site where site_code like 'rerender-%')");
		jdbc.update("delete from site_config_change where site_id in"
				+ " (select id from site where site_code like 'rerender-%')");
		jdbc.update("delete from site_config_item where site_id in"
				+ " (select id from site where site_code like 'rerender-%')");
		jdbc.update("delete from media_asset where site_id in"
				+ " (select id from site where site_code like 'rerender-%')");
		jdbc.update("delete from site where site_code like 'rerender-%'");
	}

	@Test
	void rewritesLegacyHtmlWithTheCurrentWhitelistAndKeepsMediaPlaceholders() {
		long revisionId = insertLegacyArticle(SITE, "legacy-post");

		ArticleBodyRerender.RerenderReport first = rerender.rerenderAll();

		assertThat(first.totalUpdated()).isPositive();
		String rewrittenRevisionHtml = revisionHtml(revisionId);
		String rewrittenPublishedHtml = publishedHtml(revisionId);
		assertThat(rewrittenRevisionHtml).doesNotContainIgnoringCase("<iframe")
				.doesNotContainIgnoringCase("<script")
				.contains("media://77");
		assertThat(rewrittenPublishedHtml).isEqualTo(rewrittenRevisionHtml);

		ArticleBodyRerender.RerenderReport second = rerender.rerenderAll();
		assertThat(second.totalUpdated()).as("同一份 Markdown 连续渲染两次结果不变").isZero();
		assertThat(revisionHtml(revisionId)).isEqualTo(rewrittenRevisionHtml);
		assertThat(publishedHtml(revisionId)).isEqualTo(rewrittenPublishedHtml);
	}

	@Test
	void launchParameterRunsTheTaskDuringStartup() {
		long revisionId = insertLegacyArticle("rerender-launch", "launch-post");
		assertThat(revisionHtml(revisionId)).containsIgnoringCase("<iframe");

		try (ConfigurableApplicationContext ignored = startAnotherApplication("rerender-all=true")) {
			assertThat(revisionHtml(revisionId)).doesNotContainIgnoringCase("<iframe");
		}
	}

	@Test
	void rerenderFlagIgnoresExplicitFalse() {
		assertThat(RerenderAllRunner.requested(new String[] { "--rerender-all" })).isTrue();
		assertThat(RerenderAllRunner.requested(new String[] { "--rerender-all=true" })).isTrue();
		assertThat(RerenderAllRunner.requested(new String[] { "--rerender-all=false" })).isFalse();
		assertThat(RerenderAllRunner.requested(new String[] { "--spring.profiles.active=dev" })).isFalse();
	}

	private String revisionHtml(long revisionId) {
		return jdbc.queryForObject("select body_html from article_revision where id = ?",
				String.class, revisionId);
	}

	private String publishedHtml(long revisionId) {
		return jdbc.queryForObject("select body_html from published_version where revision_id = ?",
				String.class, revisionId);
	}

	/**
	 * 直接插入"历史遗留"行：Markdown 与脏 HTML 同时存在，模拟白名单收紧前写进库的内容。
	 * 返回 Revision id，线上版本用同一个 revision_id 关联。
	 */
	private long insertLegacyArticle(String siteCode, String slug) {
		Long authorId = jdbc.queryForObject("select id from staff_account where username = ?",
				Long.class, BOOTSTRAP_USERNAME);
		Long siteId = jdbc.queryForObject("insert into site (site_code, name, enabled, created_at)"
				+ " values (?, ?, true, now()) returning id", Long.class, siteCode, "Rerender " + siteCode);
		Long columnId = jdbc.queryForObject("insert into site_column (site_id, column_code, name, parent_id,"
				+ " sort_order, enabled, version, updated_by, updated_at)"
				+ " values (?, 'news', 'News', null, 0, true, 1, ?, now()) returning id",
				Long.class, siteId, authorId);
		String markdown = "# Legacy\n\n<iframe src=\"https://evil.test/embed\"></iframe>\n\n"
				+ "![pic](media://77)\n\n<script>alert(1)</script>";
		String dirtyHtml = "<h1>Legacy</h1><iframe src=\"https://evil.test/embed\"></iframe>"
				+ "<p><img src=\"media://77\" alt=\"pic\"></p><script>alert(1)</script>";
		Long articleId = jdbc.queryForObject("insert into article (site_id, slug, column_id, publication_state,"
				+ " published_at, view_count, author_id, version, created_by, updated_by, created_at, updated_at)"
				+ " values (?, ?, ?, 'PUBLISHED', now(), 0, ?, 1, ?, ?, now(), now()) returning id",
				Long.class, siteId, slug, columnId, authorId, authorId, authorId);
		Long revisionId = jdbc.queryForObject("insert into article_revision (site_id, article_id, title, summary,"
				+ " body_markdown, body_html, access_policy, review_state, version, created_at, updated_at, updated_by)"
				+ " values (?, ?, 'Legacy', 'Legacy summary', ?, ?, 'FREE', 'APPROVED', 1, now(), now(), ?)"
				+ " returning id", Long.class, siteId, articleId, markdown, dirtyHtml, authorId);
		jdbc.update("insert into published_version (site_id, article_id, revision_id, title, summary,"
				+ " body_markdown, body_html, access_policy, published_at)"
				+ " values (?, ?, ?, 'Legacy', 'Legacy summary', ?, ?, 'FREE', now())",
				siteId, articleId, revisionId, markdown, dirtyHtml);
		return revisionId;
	}
}
