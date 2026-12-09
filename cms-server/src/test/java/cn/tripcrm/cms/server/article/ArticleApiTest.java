package cn.tripcrm.cms.server.article;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 08 验收项（HTTP 主接缝）：只填标题的草稿、两份状态独立、作者独占修改权、
 * expectedVersion 409 与对方版本/修改人、slug 规则与软删释放、字段上限、
 * 写路径渲染与净化、media:// 占位、标签归一化与上限、SEO 上限与兜底、媒体警告。
 */
class ArticleApiTest extends HttpApiSeamTest {

	private static final String NEWS = "news";
	private static final String TRAVEL = "travel";
	private static final String EDITOR = "article-editor";
	private static final String SECOND_EDITOR = "article-editor-two";
	private static final String AUDITOR = "article-auditor";
	private static final String ADMIN = "article-admin";
	private static final String OTHER_SITE_EDITOR = "article-travel-editor";
	private static final String OUTSIDER = "article-outsider";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	@Autowired
	private PasswordHasher passwordHasher;

	@Test
	void aTitleOnlyArticleIsStoredAsADraftWithTwoIndependentStates() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);

		HttpResponse<String> created = postJson(articlesPath(NEWS), "{\"title\":\"Only a title\"}");
		assertThat(created.statusCode()).isEqualTo(201);
		Map<String, Object> body = jsonOf(created);
		assertThat(body).containsEntry("title", "Only a title")
				.containsEntry("summary", "")
				.containsEntry("bodyMarkdown", "")
				.containsEntry("accessPolicy", "FREE")
				.containsEntry("publicationState", "NOT_PUBLISHED")
				.containsEntry("reviewState", "DRAFT")
				.containsEntry("version", 1)
				.containsEntry("authorUsername", EDITOR);
		assertThat(((Number) body.get("authorId")).longValue()).isEqualTo(accountId(EDITOR));
		assertThat(body.get("slug")).as("草稿可以暂不填 slug").isNull();
		assertThat(body.get("coverMediaId")).isNull();
		assertThat(tagsOf(body)).isEmpty();
		assertThat(warningsOf(body)).isEmpty();

		long articleId = idOf(body);
		assertThat(jdbc.queryForObject("select count(*) from article_revision where article_id = ?",
				Integer.class, articleId)).as("每篇文章同时只有一份 Revision").isEqualTo(1);
	}

	@Test
	void savingRendersAndSanitizesTheBodyWhileKeepingMediaPlaceholders() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		long mediaId = insertMedia(NEWS, "png");
		login(EDITOR);

		long articleId = createArticle(NEWS, "Rendering");
		String markdown = """
				## Heading

				A **strong** and *emphasised* paragraph with `inline code`.

				![cover](media://%d)

				:::video{%d}:::

				:::audio{%d}:::

				<script>alert('xss')</script>

				<img src="media://%d" onerror="alert('xss')">

				<iframe src="https://evil.example/"></iframe>
				""".formatted(mediaId, mediaId, mediaId, mediaId);
		HttpResponse<String> saved = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Rendering", "rendered-post", "A summary", markdown, null, "FREE", null, null));
		assertThat(saved.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(saved);
		String html = (String) body.get("bodyHtml");

		assertThat(body).containsEntry("bodyMarkdown", markdown);
		assertThat(html).contains("<h2>Heading</h2>")
				.contains("<strong>strong</strong>")
				.contains("<em>emphasised</em>")
				.contains("<code>inline code</code>")
				.contains("<img src=\"media://" + mediaId + "\" alt=\"cover\">")
				.contains("<video controls preload=\"metadata\" src=\"media://" + mediaId + "\">")
				.contains("<audio controls preload=\"metadata\" src=\"media://" + mediaId + "\">");
		assertThat(html).doesNotContain("<script").doesNotContain("alert('xss')")
				.doesNotContain("<iframe").doesNotContain("evil.example")
				.doesNotContain("onerror");
		assertThat(html).doesNotContain("http://").doesNotContain("https://");

		Map<String, Object> stored = jdbc.queryForMap(
				"select body_markdown, body_html from article_revision where article_id = ?", articleId);
		assertThat(stored.get("body_markdown")).as("Markdown 与 HTML 一起入库").isEqualTo(markdown);
		assertThat(stored.get("body_html")).isEqualTo(html);
	}

	@Test
	void aQuotedGreaterThanInsideAnAttributeCannotSmuggleRawHtml() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		long articleId = createArticle(NEWS, "Quoted GT");
		// 第一行畸形 HTML 会把后面的良性行吞进属性值（与浏览器一致），故良性用例单独一篇。
		String markdown = "<img alt=\"a><img src=x onerror=alert(1)>\">\n";

		HttpResponse<String> saved = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Quoted GT", "quoted-gt", "s", markdown, null, "FREE", null, null));
		assertThat(saved.statusCode()).isEqualTo(200);
		String html = (String) jsonOf(saved).get("bodyHtml");
		assertThat(html).as("引号内的 > 不得截断标签把后半段当文本放行，载荷里的 < 必须全部转义")
				.contains("&lt;img src=x onerror=alert(1)&gt;").doesNotContain("<img src=x");

		HttpResponse<String> benign = putJson(articlePath(NEWS, articleId),
				updateJson(2, "Quoted GT", "quoted-gt", "s", "<a title=\"2 > 1\" href=\"/ok\">fine</a>\n", null, "FREE", null, null));
		assertThat(benign.statusCode()).isEqualTo(200);
		assertThat((String) jsonOf(benign).get("bodyHtml")).as("良性的带 > 属性值不受影响")
				.contains("<a title=\"2 &gt; 1\" href=\"/ok\">fine</a>");
	}

	@Test
	void fencedCodeKeepsOnlyASafeLanguageClass() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		long articleId = createArticle(NEWS, "Code");
		String markdown = """
				```Java
				int a = 1 < 2 ? 1 : 0;
				```

				```bad"lang
				x
				```

				<code class="evil">raw</code> <code class="language-js">ok</code>
				""";
		HttpResponse<String> saved = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Code", "code-post", "", markdown, null, "FREE", null, null));
		assertThat(saved.statusCode()).isEqualTo(200);
		String html = (String) jsonOf(saved).get("bodyHtml");

		assertThat(html).contains("<pre><code class=\"language-java\">int a = 1 &lt; 2")
				.contains("<pre><code>x")
				.contains("<code class=\"language-js\">ok</code>")
				.contains("<code>raw</code>");
		assertThat(html).doesNotContain("evil").doesNotContain("bad");
	}

	@Test
	void tablesRenderWithAlignmentAndRaggedRows() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		long articleId = createArticle(NEWS, "Table");
		String markdown = """
				Intro line
				| Name | Qty | Note |
				|:-----|:---:|----:|
				| **a** | 1 | x \\| y |
				| b | 2 |
				| c | 3 | z | extra |

				not | a table
				still a paragraph

				<table><tr><th align="justify">h</th></tr></table>
				""";
		HttpResponse<String> saved = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Table", "table-post", "", markdown, null, "FREE", null, null));
		assertThat(saved.statusCode()).isEqualTo(200);
		String html = (String) jsonOf(saved).get("bodyHtml");

		assertThat(html).contains("<p>Intro line</p><table><thead><tr>"
				+ "<th align=\"left\">Name</th><th align=\"center\">Qty</th><th align=\"right\">Note</th>"
				+ "</tr></thead><tbody>"
				+ "<tr><td align=\"left\"><strong>a</strong></td><td align=\"center\">1</td>"
				+ "<td align=\"right\">x | y</td></tr>"
				+ "<tr><td align=\"left\">b</td><td align=\"center\">2</td><td align=\"right\"></td></tr>"
				+ "<tr><td align=\"left\">c</td><td align=\"center\">3</td><td align=\"right\">z</td></tr>"
				+ "</tbody></table>")
				.contains("<p>not | a table\nstill a paragraph</p>")
				.contains("<th>h</th>");
		assertThat(html).doesNotContain("extra").doesNotContain("justify");
	}

	@Test
	void aDraftIsSavedWithAWarningWhenTheBodyReferencesAMissingMediaAndDuplicatesAreFine()
			throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		long articleId = createArticle(NEWS, "Broken image");

		String missing = "![a](media://999999) ![b](media://999999)";
		HttpResponse<String> saved = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Broken image", "broken-image", "", missing, null, "FREE", null, null));
		assertThat(saved.statusCode()).as("引用了还不存在的媒体也照样存得下").isEqualTo(200);
		assertThat(warningsOf(jsonOf(saved))).hasSize(1);
		Map<String, Object> warning = firstWarning(saved);
		assertThat(warning).containsEntry("code", "MEDIA_NOT_FOUND");
		assertThat(((Number) warning.get("mediaId")).longValue()).isEqualTo(999999L);
		assertThat((String) jsonOf(saved).get("bodyHtml")).contains("media://999999");
		HttpResponse<String> reloaded = get(articlePath(NEWS, articleId));
		assertThat(reloaded.statusCode()).isEqualTo(200);
		assertThat(warningsOf(jsonOf(reloaded)))
				.as("重新读取草稿时仍必须报告存量正文里的缺失媒体")
				.singleElement()
				.satisfies(reloadedWarning -> assertThat(reloadedWarning)
						.containsEntry("code", "MEDIA_NOT_FOUND")
						.containsEntry("mediaId", 999999));

		long mediaId = insertMedia(NEWS, "png");
		HttpResponse<String> repeated = putJson(articlePath(NEWS, articleId),
				updateJson(2, "Broken image", "broken-image", "", 
						"![a](media://" + mediaId + ") ![b](media://" + mediaId + ")", null, "FREE", null, null));
		assertThat(repeated.statusCode()).isEqualTo(200);
		assertThat(warningsOf(jsonOf(repeated))).as("同一文章重复引用同一媒体被允许且不产生警告").isEmpty();
	}

	@Test
	void slugIsManualValidAndUniqueWithinASiteAndSoftDeleteReleasesIt() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);

		assertThat(postJson(articlesPath(NEWS), createJson("Too short", "abc")).statusCode())
				.as("slug 至少 4 个字符").isEqualTo(400);
		assertThat(jsonOf(postJson(articlesPath(NEWS), createJson("Upper", "Not-Lower")))
				.get("code")).isEqualTo("INVALID_ARTICLE_REQUEST");
		assertThat(postJson(articlesPath(NEWS), createJson("Underscore", "not_valid_slug")).statusCode())
				.as("只允许小写字母数字与连字符").isEqualTo(400);

		HttpResponse<String> first = postJson(articlesPath(NEWS), createJson("First", "valid-slug"));
		assertThat(first.statusCode()).isEqualTo(201);
		HttpResponse<String> withoutSlug = putJson(articlePath(NEWS, idOf(jsonOf(first))),
				updateJson(1, "First", null, "", "", null, "FREE", null, null));
		assertThat(withoutSlug.statusCode()).isEqualTo(200);
		assertThat(jsonOf(withoutSlug)).containsEntry("slug", "valid-slug");
		HttpResponse<String> duplicate = postJson(articlesPath(NEWS), createJson("Second", "valid-slug"));
		assertThat(duplicate.statusCode()).isEqualTo(409);
		assertThat(jsonOf(duplicate)).containsEntry("code", "ARTICLE_SLUG_CONFLICT");

		jdbc.update("update article set deleted_at = now() where slug = 'valid-slug'");
		assertThat(postJson(articlesPath(NEWS), createJson("Third", "valid-slug")).statusCode())
				.as("DELETED 文章释放的 slug 可复用").isEqualTo(201);

		createSite(TRAVEL, "Travel Site");
		addMember(TRAVEL, OTHER_SITE_EDITOR, "EDITOR");
		login(OTHER_SITE_EDITOR);
		assertThat(postJson(articlesPath(TRAVEL), createJson("Elsewhere", "valid-slug")).statusCode())
				.as("slug 只在站点内唯一").isEqualTo(201);
	}

	@Test
	void onlyTheAuthorCanEditTheirOwnDraftButOthersCanStillReadIt() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, SECOND_EDITOR, "EDITOR");
		login(EDITOR);
		long articleId = createArticle(NEWS, "Mine");

		login(SECOND_EDITOR);
		HttpResponse<String> read = get(articlePath(NEWS, articleId));
		assertThat(read.statusCode()).as("article:readAny 让同事能看到标题").isEqualTo(200);
		assertThat(jsonOf(read)).containsEntry("title", "Mine");

		HttpResponse<String> edit = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Hijacked", "hijacked", "", "", null, "FREE", null, null));
		assertThat(edit.statusCode()).as("改他人草稿被拒").isEqualTo(403);
		assertThat(jsonOf(edit)).containsEntry("code", "FORBIDDEN");

		login(EDITOR);
		assertThat((String) jsonOf(get(articlePath(NEWS, articleId))).get("title"))
				.as("被拒的修改没有落库").isEqualTo("Mine");
	}

	@Test
void aStaleExpectedVersionReturnsConflictWithTheOthersVersionAndName() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		long articleId = createArticle(NEWS, "Versioned");

		assertThat(putJson(articlePath(NEWS, articleId),
				updateJson(1, "Versioned", "versioned", "", "one", null, "FREE", null, null))
				.statusCode()).isEqualTo(200);

		HttpResponse<String> stale = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Versioned", "versioned", "", "two", null, "FREE", null, null));
		assertThat(stale.statusCode()).isEqualTo(409);
		Map<String, Object> problem = jsonOf(stale);
		assertThat(problem).containsEntry("code", "ARTICLE_VERSION_CONFLICT")
				.containsEntry("lastModifiedBy", EDITOR);
		assertThat(((Number) problem.get("currentVersion")).longValue()).isEqualTo(2);
		assertThat(((Number) problem.get("articleId")).longValue()).isEqualTo(articleId);

		HttpResponse<String> missingVersion = putJson(articlePath(NEWS, articleId),
				"{\"title\":\"Versioned\"}");
		assertThat(missingVersion.statusCode()).as("expectedVersion 必填").isEqualTo(400);
		assertThat(jsonOf(missingVersion).get("errors").toString()).contains("EXPECTED_VERSION_REQUIRED");
	}

	@Test
	void tagsAreNormalizedReusedLimitedAndNeverSilentlyTruncated() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		login(EDITOR);
		long articleId = createArticle(NEWS, "Tagged");

		HttpResponse<String> tagged = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Tagged", "tagged", "", "", null, "FREE",
						List.of("Travel", " travel ", "Trip"), null));
		assertThat(tagged.statusCode()).isEqualTo(200);
		assertThat(tagNames(jsonOf(tagged))).containsExactly("Travel", "Trip");
		assertThat(jdbc.queryForObject("select count(*) from site_tag where site_id ="
				+ " (select id from site where site_code = ?)", Integer.class, NEWS))
				.as("归一化后只创建两个标签").isEqualTo(2);

		login(ADMIN);
		assertThat(putJson(configPath(NEWS) + "/maxTagsPerArticle", configValueJson(0, 5)).statusCode())
				.isEqualTo(200);

		login(EDITOR);
		HttpResponse<String> tooMany = putJson(articlePath(NEWS, articleId),
				updateJson(2, "Tagged", "tagged", "", "", null, "FREE",
						List.of("One", "Two", "Three", "Four", "Five", "Six"), null));
		assertThat(tooMany.statusCode()).isEqualTo(400);
		Map<String, Object> problem = jsonOf(tooMany);
		assertThat(problem).containsEntry("code", "ARTICLE_TAG_LIMIT_EXCEEDED")
				.containsEntry("limit", 5);
		assertThat((String) problem.get("detail")).contains("5");
		assertThat(tagNames(jsonOf(get(articlePath(NEWS, articleId))))).as("超限时不截断也不落库")
				.containsExactly("Travel", "Trip");

		HttpResponse<String> cleared = putJson(articlePath(NEWS, articleId),
				updateJson(2, "Tagged", "tagged", "", "", null, "FREE", List.of(), null));
		assertThat(cleared.statusCode()).isEqualTo(200);
		assertThat(tagsOf(jsonOf(cleared))).as("允许 0 个标签").isEmpty();
	}

	@Test
	void fieldLimitsComeFromTheDomainAndTheSiteConfiguration() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		login(EDITOR);

		assertThat(postJson(articlesPath(NEWS), createJson("x".repeat(201), null)).statusCode())
				.as("标题 ≤200").isEqualTo(400);
		assertThat(errorReason(postJson(articlesPath(NEWS), createJson("x".repeat(201), null)),
				"title")).isEqualTo("TITLE_TOO_LONG");
		assertThat(errorReason(postJson(articlesPath(NEWS), json(Map.of("title", "Long body",
				"bodyMarkdown", "x".repeat(100001)))), "bodyMarkdown")).isEqualTo("BODY_TOO_LONG");
		assertThat(errorReason(postJson(articlesPath(NEWS), json(Map.of("title", "HTML summary",
				"summary", "<b>bold</b>"))), "summary")).isEqualTo("SUMMARY_NOT_PLAIN_TEXT");

		HttpResponse<String> defaultLimit = postJson(articlesPath(NEWS), json(Map.of("title", "Summary",
				"summary", "x".repeat(501))));
		assertThat(defaultLimit.statusCode()).as("摘要默认上限 500").isEqualTo(400);
		assertThat(errorReason(defaultLimit, "summary")).isEqualTo("SUMMARY_TOO_LONG");

		login(ADMIN);
		assertThat(putJson(configPath(NEWS) + "/summaryMaxLength", configValueJson(0, 20)).statusCode())
				.isEqualTo(200);
		login(EDITOR);
		assertThat(postJson(articlesPath(NEWS), json(Map.of("title", "Summary",
				"summary", "x".repeat(21)))).statusCode()).isEqualTo(400);
		assertThat(postJson(articlesPath(NEWS), json(Map.of("title", "Summary",
				"summary", "x".repeat(20)))).statusCode()).isEqualTo(201);
	}

	@Test
	void seoFieldsHaveUpperBoundsAndBlankFieldsFallBackToFixedRules() throws Exception {
		createSite(NEWS, "Configured News");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, ADMIN, "ADMIN");
		login(ADMIN);
		assertThat(putJson(configPath(NEWS) + "/siteName",
				json(Map.of("expectedVersion", 0, "value", "Configured News"))).statusCode()).isEqualTo(200);

		login(EDITOR);
		assertThat(postJson(articlesPath(NEWS), json(Map.of("title", "SEO",
				"seo", Map.of("title", "t".repeat(71))))).statusCode()).isEqualTo(400);
		assertThat(postJson(articlesPath(NEWS), json(Map.of("title", "SEO",
				"seo", Map.of("description", "d".repeat(171))))).statusCode()).isEqualTo(400);
		assertThat(postJson(articlesPath(NEWS), json(Map.of("title", "SEO",
				"seo", Map.of("keywords", List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")))))
				.statusCode()).isEqualTo(400);
		assertThat(postJson(articlesPath(NEWS), json(Map.of("title", "SEO",
				"seo", Map.of("keywords", List.of("k".repeat(31)))))).statusCode()).isEqualTo(400);

		String longSummary = "s".repeat(200);
		HttpResponse<String> created = postJson(articlesPath(NEWS), json(Map.of("title", "Fallback Title",
				"summary", longSummary)));
		Map<String, Object> seo = seoOf(jsonOf(created));
		assertThat(seo).containsEntry("effectiveTitle", "Fallback Title | Configured News");
		assertThat((String) seo.get("effectiveDescription")).hasSize(160);

		long mediaId = insertMedia(NEWS, "png");
		long articleId = idOf(jsonOf(created));
		HttpResponse<String> explicit = putJson(articlePath(NEWS, articleId),
				updateJson(1, "Fallback Title", "fallback-title", longSummary, "",
						null, "FREE", null, Map.of("title", "Custom SEO", "description", "Custom description",
								"keywords", List.of("alpha", "beta"), "shareImageMediaId", mediaId)));
		assertThat(explicit.statusCode()).isEqualTo(200);
		Map<String, Object> explicitSeo = seoOf(jsonOf(explicit));
		assertThat(explicitSeo).containsEntry("title", "Custom SEO")
				.containsEntry("description", "Custom description")
				.containsEntry("effectiveTitle", "Custom SEO")
				.containsEntry("effectiveDescription", "Custom description");
		assertThat((List<String>) explicitSeo.get("keywords")).containsExactly("alpha", "beta");
		assertThat(((Number) explicitSeo.get("shareImageMediaId")).longValue()).isEqualTo(mediaId);
	}

	@Test
	void accessPolicyDefaultsToFreeAndCoverImageMayBeAbsentOrPresent() throws Exception {
		createSite(NEWS, "News Site");
		addMember(NEWS, EDITOR, "EDITOR");
		login(EDITOR);
		long mediaId = insertMedia(NEWS, "jpg");

		HttpResponse<String> free = postJson(articlesPath(NEWS), json(Map.of("title", "Free")));
		assertThat(jsonOf(free)).containsEntry("accessPolicy", "FREE");
		assertThat(jsonOf(free).get("coverMediaId")).isNull();

		HttpResponse<String> subscribed = postJson(articlesPath(NEWS), json(Map.of(
				"title", "Subscribed", "accessPolicy", "SUBSCRIBED", "coverMediaId", mediaId)));
		assertThat(subscribed.statusCode()).isEqualTo(201);
		assertThat(jsonOf(subscribed)).containsEntry("accessPolicy", "SUBSCRIBED");
		assertThat(((Number) jsonOf(subscribed).get("coverMediaId")).longValue()).isEqualTo(mediaId);

		HttpResponse<String> unknownCover = postJson(articlesPath(NEWS), json(Map.of(
				"title", "Unknown cover", "coverMediaId", 999999L)));
		assertThat(unknownCover.statusCode()).as("封面指向不存在的媒体是结构性错误").isEqualTo(400);
		assertThat(errorField(unknownCover)).containsEntry("coverMediaId", "MEDIA_NOT_FOUND");
	}

	@Test
	void nonMembersAndOtherSitesGetNotFoundAndAuditorsCannotCreate() throws Exception {
		createSite(NEWS, "News Site");
		createSite(TRAVEL, "Travel Site");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		addMember(TRAVEL, OTHER_SITE_EDITOR, "EDITOR");
		insertStaffAccount(OUTSIDER);

		login(EDITOR);
		long articleId = createArticle(NEWS, "Private");

		login(AUDITOR);
		assertThat(postJson(articlesPath(NEWS), createJson("Auditor article", null)).statusCode())
				.as("AUDITOR 无 article:create").isEqualTo(403);

		login(OTHER_SITE_EDITOR);
		assertThat(get(articlePath(NEWS, articleId)).statusCode())
				.as("他站成员看不到这篇文章").isEqualTo(404);
		assertThat(jsonOf(get(articlePath(NEWS, articleId))).get("code")).isEqualTo("SITE_NOT_FOUND");

		login(OUTSIDER);
		assertThat(get(articlePath(NEWS, articleId)).statusCode())
				.as("非成员一律 404").isEqualTo(404);

		login(EDITOR);
		HttpResponse<String> missing = get(articlePath(NEWS, 999999L));
		assertThat(missing.statusCode()).isEqualTo(404);
		assertThat(jsonOf(missing)).containsEntry("code", "ARTICLE_NOT_FOUND");
	}

	// ---- helpers ----

	private void createSite(String code, String name) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + code + "\",\"name\":\"" + name + "\"}").statusCode()).isEqualTo(201);
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}

	private void insertStaffAccount(String username) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", username, passwordHasher.hash(MEMBER_PASSWORD));
	}

	private void addMember(String siteCode, String username, String role) {
		insertStaffAccount(username);
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at)"
				+ " values (?, ?, now())", siteId, accountId);
		seedMembershipRole(siteId, accountId, role);
	}

	private void login(String username) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private long accountId(String username) {
		return jdbc.queryForObject("select id from staff_account where username = ?", Long.class, username);
	}

	private long createArticle(String siteCode, String title) throws IOException, InterruptedException {
		HttpResponse<String> created = postJson(articlesPath(siteCode), createJson(title, null));
		assertThat(created.statusCode()).isEqualTo(201);
		return idOf(jsonOf(created));
	}

	private long insertMedia(String siteCode, String type) {
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long uploader = jdbc.queryForObject("select min(id) from staff_account", Long.class);
		return jdbc.queryForObject("insert into media_asset (site_id, type, original_filename,"
				+ " relative_address, thumbnail_relative_address, size_bytes, uploader_id, uploaded_at)"
				+ " values (?, ?, 'image.' || ?, ?, ?, 128, ?, now()) returning id", Long.class,
				siteId, type.toUpperCase(java.util.Locale.ROOT), type, siteCode + "/2026/01/asset." + type,
				siteCode + "/2026/01/asset-thumb.jpg", uploader);
	}

	private String articlesPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/articles";
	}

	private String articlePath(String siteCode, long articleId) {
		return articlesPath(siteCode) + "/" + articleId;
	}

	private String configPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/config";
	}

	private String createJson(String title, String slug) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("title", title);
		if (slug != null) {
			body.put("slug", slug);
		}
		return json(body);
	}

	private String updateJson(long expectedVersion, String title, String slug, String summary, String markdown,
			Long coverMediaId, String accessPolicy, List<String> tags, Map<String, Object> seo) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("expectedVersion", expectedVersion);
		body.put("title", title);
		body.put("slug", slug);
		body.put("summary", summary);
		body.put("bodyMarkdown", markdown);
		body.put("coverMediaId", coverMediaId);
		body.put("accessPolicy", accessPolicy);
		if (tags != null) {
			body.put("tagNames", tags);
		}
		if (seo != null) {
			body.put("seo", seo);
		}
		return json(body);
	}

	private String configValueJson(long expectedVersion, Object value) {
		return json(Map.of("expectedVersion", expectedVersion, "value", value));
	}

	private String json(Map<String, Object> payload) {
		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}

	private long idOf(Map<String, Object> article) {
		return ((Number) article.get("id")).longValue();
	}

	private Object errorReason(HttpResponse<String> response, String field) throws IOException {
		Object errors = jsonOf(response).get("errors");
		return ((Map<?, ?>) errors).get(field);
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> errorField(HttpResponse<String> response) throws IOException {
		return (Map<String, Object>) jsonOf(response).get("errors");
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> tagsOf(Map<String, Object> article) {
		return (List<Map<String, Object>>) article.get("tags");
	}

	private List<String> tagNames(Map<String, Object> article) {
		return tagsOf(article).stream().map(tag -> (String) tag.get("name")).toList();
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> warningsOf(Map<String, Object> article) {
		return (List<Map<String, Object>>) article.get("warnings");
	}

	private Map<String, Object> firstWarning(HttpResponse<String> response) throws IOException {
		return warningsOf(jsonOf(response)).getFirst();
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> seoOf(Map<String, Object> article) {
		return (Map<String, Object>) article.get("seo");
	}
}
