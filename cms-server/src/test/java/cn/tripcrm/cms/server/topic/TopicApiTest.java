package cn.tripcrm.cms.server.topic;

import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** 专题主流程只通过真实 HTTP 与管理/公开读模型观察。 */
class TopicApiTest extends HttpApiSeamTest {

	@Autowired
	private PasswordHasher passwordHasher;

	@Test
	void topicOnlyEditorCanSearchPublishedArticleCandidatesWithoutArticleReviewPermission() throws Exception {
		createSite("news", "News");
		addEditor();
		addAuditor();
		addMember("news", "topic-admin", "ADMIN");
		long firstArticleId = createPublishedArticle("soil-basics", "阳台选土入门");
		long secondArticleId = createPublishedArticle("potting-basics", "阳台配土进阶");
		Long siteId = jdbc.queryForObject("select id from site where site_code = 'news'", Long.class);
		Long topicEditorId = jdbc.queryForObject("select id from staff_account where username = 'topic-editor'", Long.class);
		long customRoleId = jdbc.queryForObject("insert into rbac_role (site_id, code, name, built_in) "
				+ "values (?, 'TOPIC_ONLY', 'Topic only', false) returning id", Long.class, siteId);
		jdbc.update("insert into rbac_role_permission (role_id, permission) values (?, 'topic:create'), (?, 'topic:update')",
				customRoleId, customRoleId);
		jdbc.update("delete from rbac_membership_role where membership_id in "
				+ "(select id from site_membership where site_id = ? and staff_account_id = ?)", siteId, topicEditorId);
		jdbc.update("insert into rbac_membership_role (site_id, membership_id, role_id) "
				+ "select site_id, id, ? from site_membership where site_id = ? and staff_account_id = ?",
				customRoleId, siteId, topicEditorId);

		login("topic-editor");
		Map<String, Object> me = jsonOf(get("/api/admin/me"));
		assertThat(me.toString()).contains("TOPIC_ONLY", "topic:create", "topic:update").doesNotContain("article:readAny");

		HttpResponse<String> firstPage = get(topicsPath() + "/article-candidates?q=阳台&page=0&size=1");
		assertThat(firstPage.statusCode()).as(firstPage.body()).isEqualTo(200);
		Map<String, Object> page = jsonOf(firstPage);
		assertThat(page).containsEntry("total", 2).containsEntry("page", 0).containsEntry("size", 1)
				.containsEntry("totalPages", 2);
		List<Map<String, Object>> firstItems = itemsOf(page);
		assertThat(firstItems).singleElement().satisfies(item -> {
			assertThat(item).containsOnlyKeys("id", "title");
			assertThat(((Number) item.get("id")).longValue()).isEqualTo(secondArticleId);
		});
		List<Map<String, Object>> secondItems = itemsOf(jsonOf(get(topicsPath()
				+ "/article-candidates?q=阳台&page=1&size=1")));
		assertThat(secondItems).singleElement().satisfies(item -> {
			assertThat(((Number) item.get("id")).longValue()).isEqualTo(firstArticleId);
			assertThat(item).containsEntry("title", "阳台选土入门");
		});
		assertThat(get(topicsPath() + "/article-candidates?q=不存在").body()).contains("\"total\":0");
		assertThat(get(topicsPath() + "/article-candidates?size=51").statusCode()).isEqualTo(400);
	}

	@Test
	void reviewDecisionMustBeExplicitAndInvalidLinksOrMediaTypesCannotBeSubmitted() throws Exception {
		createSite("news", "News");
		addEditor();
		addAuditor();
		long id = createReadyTopic();
		postJson(topicsPath() + "/" + id + "/submission", "{\"expectedVersion\":2}");

		login("topic-auditor");
		HttpResponse<String> unknown = postJson(topicsPath() + "/" + id + "/review",
				"{\"expectedVersion\":3,\"decision\":\"UNKNOWN\",\"reason\":\"无效决定\"}");
		assertThat(unknown.statusCode()).as(unknown.body()).isEqualTo(400);
		assertThat(jsonOf(unknown)).containsEntry("code", "TOPIC_INVALID_DOCUMENT");
		assertThat(jsonOf(get(topicsPath() + "/" + id))).containsEntry("version", 3)
				.containsEntry("reviewState", "IN_REVIEW");

		login("topic-editor");
		assertThat(delete(topicsPath() + "/" + id + "/submission?expectedVersion=3").statusCode()).isEqualTo(200);
		long videoId = insertMedia("news", "mp4");
		String invalid = """
				{"expectedVersion":4,"title":"非法区块","slug":"balcony-gardening",
				"sections":[{"key":"11111111-1111-4111-8111-111111111111","layout":"SINGLE",
				"primary":{"key":"22222222-2222-4222-8222-222222222222","type":"HERO","title":"标题",
				"imageMediaId":%d,"imageAlt":"配图","links":[{"label":"","target":""}]}}]}
				""".formatted(videoId);
		assertThat(putJson(topicsPath() + "/" + id, invalid).statusCode()).as("草稿可暂留空链接").isEqualTo(200);
		assertThat(postJson(topicsPath() + "/" + id + "/submission", "{\"expectedVersion\":5}").statusCode()).isEqualTo(400);
		String wrongMedia = invalid.replace("\"expectedVersion\":4", "\"expectedVersion\":5")
						.replace("\"links\":[{\"label\":\"\",\"target\":\"\"}]", "\"links\":[]");
		HttpResponse<String> wrongMediaSaved = putJson(topicsPath() + "/" + id, wrongMedia);
		assertThat(wrongMediaSaved.statusCode()).as(wrongMediaSaved.body()).isEqualTo(200);
		assertThat(postJson(topicsPath() + "/" + id + "/submission", "{\"expectedVersion\":6}").statusCode()).isEqualTo(400);
	}

	@Test
	void publicSummaryPaginationIncludesOnlyTopicsWithACurrentPublishedSnapshot() throws Exception {
		createSite("news", "News");
		addEditor();
		addAuditor();
		long publishedId = createReadyTopic();
		publish(publishedId, 2);
		login("topic-editor");
		long draftId = ((Number) jsonOf(postJson(topicsPath(), "{\"title\":\"仅草稿\"}")).get("id")).longValue();
		assertThat(draftId).isPositive();
		assertThat(get(publicTopicPath()).statusCode()).isEqualTo(200);
		HttpResponse<String> response = get("/api/public/sites/news/topics?page=0&size=100");
		assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
		Map<String, Object> page = jsonOf(response);
		assertThat(page).containsEntry("total", 1);
		assertThat(itemsOf(page)).singleElement().satisfies(item ->
				assertThat(item).containsOnlyKeys("id", "slug", "title", "summary", "coverMediaUrl", "publishedAt")
						.containsEntry("slug", "balcony-gardening"));
	}

	@Test
	void titleOnlyDraftCanBeSavedAndSubmittedOnlyAfterPublicationFieldsAreReady() throws Exception {
		createSite("news", "News");
		addEditor();
		login("topic-editor");

		HttpResponse<String> created = postJson(topicsPath(), "{\"title\":\"新手阳台种菜指南\"}");
		assertThat(created.statusCode()).isEqualTo(201);
		Map<String, Object> draft = jsonOf(created);
		assertThat(draft).containsEntry("title", "新手阳台种菜指南")
				.containsEntry("publicationState", "NOT_PUBLISHED")
				.containsEntry("reviewState", "DRAFT")
				.containsEntry("authorUsername", "topic-editor")
				.containsEntry("version", 1);
		assertThat(draft.get("slug")).isNull();
		long id = ((Number) draft.get("id")).longValue();

		HttpResponse<String> incomplete = postJson(topicsPath() + "/" + id + "/submission",
				"{\"expectedVersion\":1}");
		assertThat(incomplete.statusCode()).isEqualTo(400);
		assertThat(jsonOf(incomplete)).containsEntry("code", "TOPIC_INVALID_DOCUMENT");

		String body = """
				{"expectedVersion":1,"title":"新手阳台种菜指南","slug":"balcony-gardening",
				"summary":"从配土到收获","sections":[{"key":"11111111-1111-4111-8111-111111111111",
				"layout":"SINGLE","primary":{"key":"22222222-2222-4222-8222-222222222222",
				"type":"HERO","title":"从第一盆土开始","description":"新手也能上手","links":[]}}]}
				""";
		assertThat(putJson(topicsPath() + "/" + id, body).statusCode()).isEqualTo(200);
		assertThat(jsonOf(get(topicsPath() + "/" + id))).containsEntry("slug", "balcony-gardening")
				.containsEntry("version", 2);
		assertThat(postJson(topicsPath() + "/" + id + "/submission", "{\"expectedVersion\":2}")
				.statusCode()).isEqualTo(200);
	}

	@Test
	void missingReferencesAreDraftWarningsButCannotBeSubmitted() throws Exception {
		createSite("news", "News");
		addEditor();
		login("topic-editor");
		long id = ((Number) jsonOf(postJson(topicsPath(), "{\"title\":\"待补素材\"}")).get("id")).longValue();
		String body = """
				{"expectedVersion":1,"title":"待补素材","slug":"unfinished",
				"sections":[{"key":"11111111-1111-4111-8111-111111111111","layout":"SPLIT",
				"primary":{"key":"22222222-2222-4222-8222-222222222222","type":"MEDIA",
				"items":[{"mediaId":999999,"alt":"待补图片"}]},
				"secondary":{"key":"33333333-3333-4333-8333-333333333333","type":"ARTICLE_LIST",
				"articleIds":[999998]}}]}
				""";
		HttpResponse<String> saved = putJson(topicsPath() + "/" + id, body);
		assertThat(saved.statusCode()).as(saved.body()).isEqualTo(200);
		assertThat(jsonOf(saved).get("warnings").toString()).contains("MEDIA_NOT_FOUND", "ARTICLE_NOT_FOUND");
		HttpResponse<String> submission = postJson(topicsPath() + "/" + id + "/submission", "{\"expectedVersion\":2}");
		assertThat(submission.statusCode()).isEqualTo(400);
		assertThat(jsonOf(submission)).containsEntry("code", "TOPIC_MEDIA_NOT_FOUND");
	}

	@Test
	void allBlocksAreRenderedFromSafeServerContent() throws Exception {
		createSite("news", "News");
		addEditor();
		addAuditor();
		long id = createReadyTopic();
		String body = """
				{"expectedVersion":2,"title":"六类内容块","slug":"balcony-gardening","summary":"完整专题",
				"coverMediaId":%d,"sections":[{"key":"11111111-1111-4111-8111-111111111111","layout":"SPLIT",
				"primary":{"key":"22222222-2222-4222-8222-222222222222","type":"HERO","eyebrow":"种植手册","title":"从第一盆土开始","description":"新手也能上手","imageMediaId":%d,"imageAlt":"花盆与幼苗","alignment":"LEFT","links":[{"label":"了解详情","kind":"EXTERNAL","target":"https://example.com/help"}]},
				"secondary":{"key":"33333333-3333-4333-8333-333333333333","type":"RICH_TEXT","heading":"安全正文","bodyMarkdown":"**加粗**<script>alert(1)</script>![配图](media://%d)","bodyHtml":"<script>客户端不可信</script>"}},
				{"key":"44444444-4444-4444-8444-444444444444","layout":"SINGLE","primary":{"key":"55555555-5555-4555-8555-555555555555","type":"ARTICLE_LIST","heading":"入门文章","description":"按当前线上状态展示","layout":"GRID","articleIds":[%d]}},
				{"key":"99999999-9999-4999-8999-999999999999","layout":"SINGLE","primary":{"key":"aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa","type":"MEDIA","heading":"配土演示","display":"GRID","items":[{"mediaId":%d,"alt":"种植照片","caption":"准备土壤"},{"mediaId":%d,"alt":"配土视频","caption":"演示视频"}]}},
				{"key":"66666666-6666-4666-8666-666666666666","layout":"SPLIT",
				"primary":{"key":"77777777-7777-4777-8777-777777777777","type":"PROMOTION","heading":"工具推荐","cards":[{"title":"花盆","description":"人工维护文案","mediaId":%d,"alt":"陶土花盆","displayPrice":"￥29 起","link":{"label":"选购","kind":"EXTERNAL","target":"https://example.com/pots"}}]},
				"secondary":{"key":"88888888-8888-4888-8888-888888888888","type":"ACTION_GROUP","heading":"下一步","description":"继续探索","alignment":"CENTER","links":[{"label":"常见问题","kind":"ANCHOR","target":"#faq"}]}}]}
				""".formatted(insertMedia("news", "png"), insertMedia("news", "png"), insertMedia("news", "png"),
						createPublishedArticle(), insertMedia("news", "png"), insertMedia("news", "mp4"), insertMedia("news", "png"));
		HttpResponse<String> saved = putJson(topicsPath() + "/" + id, body);
		assertThat(saved.statusCode()).as(saved.body()).isEqualTo(200);
		assertThat(saved.body()).doesNotContain("客户端不可信");
		assertThat(saved.body()).contains("<strong>加粗</strong>");
		assertThat(postJson(topicsPath() + "/" + id + "/submission", "{\"expectedVersion\":3}").statusCode()).isEqualTo(200);
		login("topic-auditor");
		assertThat(postJson(topicsPath() + "/" + id + "/review", "{\"expectedVersion\":4,\"decision\":\"APPROVE\"}").statusCode()).isEqualTo(200);
		String publicBody = get(publicTopicPath()).body();
		assertThat(publicBody).contains("HERO", "RICH_TEXT", "PROMOTION", "ACTION_GROUP", "https://example.com/help", "#faq", "<strong>加粗</strong>");
		assertThat(publicBody).doesNotContain("bodyMarkdown", "articleIds", "<script>", "客户端不可信");
	}

	@Test
	void richTextMediaIsProtectedUntilItsDraftTopicIsDeleted() throws Exception {
		createSite("news", "News");
		addEditor();
		addMember("news", "topic-admin", "ADMIN");
		long mediaId = insertMedia("news", "png");
		login("topic-editor");
		long topicId = ((Number) jsonOf(postJson(topicsPath(), "{\"title\":\"图文草稿\"}")).get("id")).longValue();
		String body = """
				{"expectedVersion":1,"title":"图文草稿","slug":"illustrated-draft",
				"sections":[{"key":"11111111-1111-4111-8111-111111111111","layout":"SINGLE",
				"primary":{"key":"22222222-2222-4222-8222-222222222222","type":"RICH_TEXT",
				"bodyMarkdown":"![种植照片](media://%d)"}}]}
				""".formatted(mediaId);
		assertThat(putJson(topicsPath() + "/" + topicId, body).statusCode()).isEqualTo(200);

		login("topic-admin");
		HttpResponse<String> deletion = delete("/api/admin/sites/news/media/" + mediaId);
		assertThat(deletion.statusCode()).as(deletion.body()).isEqualTo(409);
		assertThat(jsonOf(deletion)).containsEntry("code", "MEDIA_HAS_REFERENCES");
		assertThat(delete(topicsPath() + "/" + topicId + "?expectedVersion=2").statusCode()).isEqualTo(204);
		assertThat(delete("/api/admin/sites/news/media/" + mediaId).statusCode()).isEqualTo(204);
	}

	@Test
	void republicationWithdrawalAndDeletionReplaceThePublicSnapshotImmediately() throws Exception {
		createSite("news", "News");
		addEditor();
		addAuditor();
		addMember("news", "topic-admin", "ADMIN");
		long id = createReadyTopic();
		publish(id, 2);
		assertThat(jsonOf(get(publicTopicPath()))).containsEntry("title", "新手阳台种菜指南");

		login("topic-editor");
		assertThat(putJson(topicsPath() + "/" + id, readyBody(4, "第二版专题")).statusCode()).isEqualTo(200);
		assertThat(jsonOf(get(publicTopicPath()))).containsEntry("title", "新手阳台种菜指南");
		publish(id, 5);
		assertThat(jsonOf(get(publicTopicPath()))).containsEntry("title", "第二版专题");

		login("topic-auditor");
		HttpResponse<String> withdrawn = postJson(topicsPath() + "/" + id + "/withdrawal",
				"{\"expectedVersion\":7,\"reason\":\"临时下线\"}");
		assertThat(withdrawn.statusCode()).as(withdrawn.body()).isEqualTo(200);
		assertThat(get(publicTopicPath()).statusCode()).isEqualTo(404);

		publish(id, 8);
		assertThat(get(publicTopicPath()).statusCode()).isEqualTo(200);
		login("topic-auditor");
		assertThat(postJson(topicsPath() + "/" + id + "/withdrawal",
				"{\"expectedVersion\":10,\"reason\":\"归档\"}").statusCode()).isEqualTo(200);
		login("topic-admin");
		assertThat(delete(topicsPath() + "/" + id + "?expectedVersion=11").statusCode()).isEqualTo(204);
		assertThat(get(publicTopicPath()).statusCode()).isEqualTo(404);
	}

	@Test
	void theMostRecentSupersededSnapshotSurvivesPruningWithoutOrphanMediaReferences() throws Exception {
		createSite("news", "News");
		addEditor();
		addAuditor();
		addMember("news", "topic-admin", "ADMIN");
		long firstImage = insertMedia("news", "png");
		long secondImage = insertMedia("news", "png");
		long id = createReadyTopic();
		login("topic-editor");
		assertThat(putJson(topicsPath() + "/" + id, readyBody(2, "第一版")
				.replace("\"summary\":\"从配土到收获\"", "\"summary\":\"从配土到收获\",\"coverMediaId\":" + firstImage)).statusCode()).isEqualTo(200);
		publish(id, 3);
		login("topic-editor");
		assertThat(putJson(topicsPath() + "/" + id, readyBody(5, "第二版")
				.replace("\"summary\":\"从配土到收获\"", "\"summary\":\"从配土到收获\",\"coverMediaId\":" + secondImage)).statusCode()).isEqualTo(200);
		publish(id, 6);
		login("topic-editor");
		assertThat(putJson(topicsPath() + "/" + id, readyBody(8, "第三版")).statusCode()).isEqualTo(200);
		publish(id, 9);

		login("topic-admin");
		HttpResponse<String> historical = delete("/api/admin/sites/news/media/" + secondImage);
		assertThat(historical.statusCode()).as(historical.body()).isEqualTo(409);
		assertThat(jdbc.queryForObject("select count(*) from published_topic_version where topic_id=?",
				Integer.class, id)).as("只保留当前版本与一份历史快照").isEqualTo(2);
		assertThat(jdbc.queryForObject("select count(*) from topic_media_reference r"
				+ " where r.owner_type='PUBLISHED_VERSION' and not exists"
				+ " (select 1 from published_topic_version p where p.id=r.owner_id)", Integer.class))
				.as("被裁剪版本不能遗留孤儿引用").isZero();
		assertThat(delete("/api/admin/sites/news/media/" + firstImage).statusCode())
				.as("第一版 Revision 仍保留，因此仍禁删")
				.isEqualTo(409);
	}

	@Test
	void pruningASupersededSnapshotDoesNotDeleteMediaRetainedByOtherVersions() throws Exception {
		createSite("news", "News");
		addEditor();
		addAuditor();
		addMember("news", "topic-admin", "ADMIN");
		long sharedImage = insertMedia("news", "png");
		long id = createReadyTopic();
		login("topic-editor");
		assertThat(putJson(topicsPath() + "/" + id, readyBody(2, "第一版")
				.replace("\"summary\":\"从配土到收获\"", "\"summary\":\"从配土到收获\",\"coverMediaId\":" + sharedImage)).statusCode()).isEqualTo(200);
		publish(id, 3);
		login("topic-editor");
		assertThat(putJson(topicsPath() + "/" + id, readyBody(5, "第二版")).statusCode()).isEqualTo(200);
		publish(id, 6);
		login("topic-editor");
		assertThat(putJson(topicsPath() + "/" + id, readyBody(8, "第三版")).statusCode()).isEqualTo(200);
		publish(id, 9);

		login("topic-admin");
		assertThat(delete("/api/admin/sites/news/media/" + sharedImage).statusCode())
				.as("历史 Revision 仍引用该媒体，裁剪已重复的线上引用不能误删媒体")
				.isEqualTo(409);
	}

	@Test
	void presentationBackgroundAndSectionKeysAreValidatedBeforeSaving() throws Exception {
		createSite("news", "News");
		addEditor();
		long id = createReadyTopic();
		String invalidWidth = readyBody(2, "非法展示配置")
				.replace("\"sections\":", "\"presentation\":{\"theme\":\"SITE_DEFAULT\",\"width\":\"FULL\"},\"sections\":");
		assertThat(putJson(topicsPath() + "/" + id, invalidWidth).statusCode()).isEqualTo(400);
		String invalidBackground = readyBody(2, "非法区块背景")
				.replace("\"layout\":\"SINGLE\"", "\"layout\":\"SINGLE\",\"background\":\"CUSTOM\"");
		assertThat(putJson(topicsPath() + "/" + id, invalidBackground).statusCode()).isEqualTo(400);
		String invalidKey = readyBody(2, "非法区块键")
				.replace("11111111-1111-4111-8111-111111111111", "section-1");
		assertThat(putJson(topicsPath() + "/" + id, invalidKey).statusCode()).isEqualTo(400);
		assertThat(jsonOf(get(topicsPath() + "/" + id))).containsEntry("title", "新手阳台种菜指南")
				.containsEntry("version", 2);
	}

	@Test
	void atMostTwoHundredArticleReferencesAreAllowedAcrossTheDocument() throws Exception {
		createSite("news", "News");
		addEditor();
		long id = createReadyTopic();
		String blocks = java.util.stream.IntStream.range(0, 11).mapToObj(index -> """
				{"key":"%s","layout":"SINGLE","primary":{"key":"%s","type":"ARTICLE_LIST",
				"articleIds":[%s]}}
				""".formatted(java.util.UUID.nameUUIDFromBytes(("section-" + index).getBytes(java.nio.charset.StandardCharsets.UTF_8)),
						java.util.UUID.nameUUIDFromBytes(("block-" + index).getBytes(java.nio.charset.StandardCharsets.UTF_8)),
						java.util.stream.IntStream.rangeClosed(1, 20).mapToObj(String::valueOf)
								.collect(java.util.stream.Collectors.joining(",")))).collect(java.util.stream.Collectors.joining(","));
		HttpResponse<String> saved = putJson(topicsPath() + "/" + id,
				"{\"expectedVersion\":2,\"title\":\"超限文章引用\",\"slug\":\"balcony-gardening\",\"sections\":[" + blocks + "]}");
		assertThat(saved.statusCode()).as(saved.body()).isEqualTo(400);
		assertThat(jsonOf(saved)).containsEntry("code", "TOPIC_INVALID_DOCUMENT");
		assertThat(jsonOf(get(topicsPath() + "/" + id))).containsEntry("version", 2);
	}

	@Test
	void closedBlockFieldsRejectUnsupportedValuesBeforeADraftIsStored() throws Exception {
		createSite("news", "News");
		addEditor();
		long id = createReadyTopic();
		assertThat(putJson(topicsPath() + "/" + id, readyBody(2, "非法媒体布局")
				.replace("\"type\":\"HERO\"", "\"type\":\"MEDIA\",\"display\":\"CAROUSEL\"")
				.replace("\"description\":\"新手也能上手\",\"links\":[]", "\"items\":[]")).statusCode()).isEqualTo(400);
		assertThat(putJson(topicsPath() + "/" + id, readyBody(2, "非法文章布局")
				.replace("\"type\":\"HERO\"", "\"type\":\"ARTICLE_LIST\",\"layout\":\"MASONRY\"")
				.replace("\"description\":\"新手也能上手\",\"links\":[]", "\"articleIds\":[]")).statusCode()).isEqualTo(400);
		assertThat(putJson(topicsPath() + "/" + id, readyBody(2, "非法对齐")
				.replace("\"type\":\"HERO\"", "\"type\":\"HERO\",\"alignment\":\"FREE\"")).statusCode()).isEqualTo(400);
		assertThat(jsonOf(get(topicsPath() + "/" + id))).containsEntry("version", 2);
	}

	@Test
	void unsafeLinksAreRejectedBeforeADraftIsStored() throws Exception {
		createSite("news", "News");
		addEditor();
		long id = createReadyTopic();
		HttpResponse<String> rejected = putJson(topicsPath() + "/" + id, readyBody(2, "非法链接")
				.replace("\"links\":[]", "\"links\":[{\"label\":\"危险\",\"kind\":\"EXTERNAL\",\"target\":\"javascript:alert(1)\"}]"));
		assertThat(rejected.statusCode()).isEqualTo(400);
		assertThat(jsonOf(rejected)).containsEntry("code", "TOPIC_INVALID_LINK");
		assertThat(jsonOf(get(topicsPath() + "/" + id))).containsEntry("title", "新手阳台种菜指南").containsEntry("version", 2);
	}

	@Test
	void independentReviewPublishesAFrozenViewAndPreviewsDoNotPersistOrLeakDrafts() throws Exception {
		createSite("news", "News");
		addEditor();
		addAuditor();
		long id = createReadyTopic();

		assertThat(get(publicTopicPath()).statusCode()).isEqualTo(404);
		assertThat(postJson(topicsPath() + "/" + id + "/submission",
				"{\"expectedVersion\":2,\"note\":\"请审核首版\"}").statusCode()).isEqualTo(200);
		assertThat(putJson(topicsPath() + "/" + id, readyBody(3, "待审不可覆盖")).statusCode())
				.isEqualTo(409);

		login("topic-auditor");
		HttpResponse<String> approved = postJson(topicsPath() + "/" + id + "/review",
				"{\"expectedVersion\":3,\"decision\":\"APPROVE\"}");
		assertThat(approved.statusCode()).isEqualTo(200);
		assertThat(jsonOf(approved)).containsEntry("publicationState", "PUBLISHED")
				.containsEntry("version", 4);

		Map<String, Object> published = jsonOf(get(publicTopicPath()));
		assertThat(published).containsEntry("title", "新手阳台种菜指南")
				.doesNotContainKeys("reviewState", "submissionNote", "publishAt", "authorId", "publishedContent");
		assertThat(published.toString()).doesNotContain("bodyMarkdown", "mediaId", "articleId");

		login("topic-editor");
		HttpResponse<String> preview = postJson(topicsPath() + "/" + id + "/preview", readyBody(4, "仅预览的新标题"));
		assertThat(preview.statusCode()).isEqualTo(200);
		assertThat(preview.headers().firstValue("Cache-Control")).hasValueSatisfying(value -> assertThat(value).contains("no-store"));
		assertThat(preview.headers().firstValue("X-Robots-Tag")).hasValue("noindex, nofollow");
		assertThat(jsonOf(preview)).containsEntry("title", "仅预览的新标题");
		assertThat(jsonOf(get(topicsPath() + "/" + id))).containsEntry("title", "新手阳台种菜指南").containsEntry("version", 4);

		HttpResponse<String> saved = putJson(topicsPath() + "/" + id, readyBody(4, "下一版草稿")
				.replace("从第一盆土开始", "修改后的主视觉")
				.replace("],\"seo\"", ","
						+ "{\"key\":\"33333333-3333-4333-8333-333333333333\",\"layout\":\"SINGLE\","
						+ "\"primary\":{\"key\":\"44444444-4444-4444-8444-444444444444\","
						+ "\"type\":\"HERO\",\"title\":\"新增主视觉\",\"links\":[]}}],\"seo\""));
		assertThat(saved.statusCode()).as(saved.body()).isEqualTo(200);
		assertThat(jsonOf(saved)).containsEntry("title", "下一版草稿");
		assertThat(jsonOf(get(publicTopicPath()))).containsEntry("title", "新手阳台种菜指南");

		login("topic-auditor");
		Map<String, Object> diff = jsonOf(get(topicsPath() + "/" + id + "/diff"));
		assertThat(diff).containsEntry("titleChanged", true).containsEntry("sectionCountBefore", 1)
				.containsEntry("sectionCountAfter", 2);
		assertThat((List<String>) diff.get("sectionOrderBefore"))
				.containsExactly("11111111-1111-4111-8111-111111111111");
		assertThat((List<String>) diff.get("sectionOrderAfter")).containsExactly(
				"11111111-1111-4111-8111-111111111111", "33333333-3333-4333-8333-333333333333");
		assertThat((List<Map<String, Object>>) diff.get("blocks")).anySatisfy(block -> assertThat(block)
				.containsEntry("key", "22222222-2222-4222-8222-222222222222").containsEntry("position", "1.1")
				.containsEntry("type", "HERO").containsEntry("change", "CONTENT_AND_REFERENCES"))
				.anySatisfy(block -> assertThat(block).containsEntry("position", "2.1")
						.containsEntry("change", "ADDED"));
	}
	private long createReadyTopic() throws Exception {
		login("topic-editor");
		long id = ((Number) jsonOf(postJson(topicsPath(), "{\"title\":\"新手阳台种菜指南\"}")).get("id")).longValue();
		assertThat(putJson(topicsPath() + "/" + id, readyBody(1, "新手阳台种菜指南")).statusCode()).isEqualTo(200);
		return id;
	}

	private void publish(long id, long expectedVersion) throws Exception {
		login("topic-editor");
		HttpResponse<String> submitted = postJson(topicsPath() + "/" + id + "/submission", "{\"expectedVersion\":" + expectedVersion + "}");
		assertThat(submitted.statusCode()).as(submitted.body()).isEqualTo(200);
		login("topic-auditor");
		HttpResponse<String> reviewed = postJson(topicsPath() + "/" + id + "/review",
				"{\"expectedVersion\":" + (expectedVersion + 1) + ",\"decision\":\"APPROVE\"}");
		assertThat(reviewed.statusCode()).as(reviewed.body()).isEqualTo(200);
	}

	private String readyBody(long expectedVersion, String title) {
		return """
				{"expectedVersion":%d,"title":"%s","slug":"balcony-gardening","summary":"从配土到收获",
				"sections":[{"key":"11111111-1111-4111-8111-111111111111","layout":"SINGLE",
				"primary":{"key":"22222222-2222-4222-8222-222222222222","type":"HERO","title":"从第一盆土开始",
				"description":"新手也能上手","links":[]}}],"seo":{"keywords":["阳台","种植"]}}
				""".formatted(expectedVersion, title);
	}

	private long createPublishedArticle() throws Exception {
		addMember("news", "topic-admin", "ADMIN");
		return createPublishedArticle("soil-basics", "选土入门");
	}

	private long createPublishedArticle(String slug, String title) throws Exception {
		login("topic-admin");
		HttpResponse<String> column = postJson("/api/admin/sites/news/columns", "{\"code\":\"guides-" + slug + "\",\"name\":\"种植指南\",\"sortOrder\":10}");
		assertThat(column.statusCode()).isEqualTo(201);
		long columnId = ((Number) jsonOf(column).get("id")).longValue();
		login("topic-editor");
		HttpResponse<String> created = postJson("/api/admin/sites/news/articles",
				"{\"title\":\"" + title + "\",\"slug\":\"" + slug + "\",\"columnId\":" + columnId + ",\"bodyMarkdown\":\"疏松透气的土\"}");
		assertThat(created.statusCode()).isEqualTo(201);
		long articleId = ((Number) jsonOf(created).get("id")).longValue();
		assertThat(postJson("/api/admin/sites/news/articles/" + articleId + "/submission",
				"{\"expectedVersion\":1}").statusCode()).isEqualTo(200);
		login("topic-auditor");
		assertThat(postJson("/api/admin/sites/news/articles/" + articleId + "/reviews",
				"{\"expectedVersion\":2,\"decision\":\"APPROVE\"}").statusCode()).as("文章审核发布").isEqualTo(200);
		login("topic-editor");
		return articleId;
	}

	private long insertMedia(String siteCode, String type) {
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long uploader = jdbc.queryForObject("select min(id) from staff_account", Long.class);
		return jdbc.queryForObject("insert into media_asset (site_id, type, original_filename,"
				+ " relative_address, thumbnail_relative_address, size_bytes, uploader_id, uploaded_at)"
				+ " values (?, ?, 'asset.' || ?, ?, null, 128, ?, now()) returning id", Long.class,
				siteId, type.toUpperCase(java.util.Locale.ROOT), type, siteCode + "/2026/01/" + java.util.UUID.randomUUID() + "." + type, uploader);
	}

	private String publicTopicPath() {
		return "/api/public/sites/news/topics/balcony-gardening";
	}

	private void createSite(String code, String name) throws Exception {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD)).statusCode())
				.isEqualTo(200);
		assertThat(postJson("/api/admin/sites", "{\"siteCode\":\"" + code + "\",\"name\":\"" + name + "\"}")
				.statusCode()).isEqualTo(201);
	}

	private void addEditor() {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values ('topic-editor', ?, true, now())", passwordHasher.hash("MemberPassword123"));
		Long siteId = jdbc.queryForObject("select id from site where site_code = 'news'", Long.class);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = 'topic-editor'", Long.class);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at) values (?, ?, now()) "
				+ "on conflict (site_id, staff_account_id) do nothing", siteId, accountId);
		seedMembershipRole(siteId, accountId, "EDITOR");
	}

	private void addAuditor() {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values ('topic-auditor', ?, true, now())", passwordHasher.hash("MemberPassword123"));
		Long siteId = jdbc.queryForObject("select id from site where site_code = 'news'", Long.class);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = 'topic-auditor'", Long.class);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at) values (?, ?, now()) "
				+ "on conflict (site_id, staff_account_id) do nothing", siteId, accountId);
		seedMembershipRole(siteId, accountId, "AUDITOR");
	}

	private void addMember(String siteCode, String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now()) on conflict (username) do nothing", username, passwordHasher.hash("MemberPassword123"));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class, username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at) values (?, ?, now()) "
				+ "on conflict (site_id, staff_account_id) do nothing", siteId, accountId);
		seedMembershipRole(siteId, accountId, role);
	}

	private void login(String username) throws Exception {
		assertThat(postJson("/api/admin/login", loginBody(username, "MemberPassword123")).statusCode()).isEqualTo(200);
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(Map<String, Object> page) {
		return (List<Map<String, Object>>) page.get("items");
	}

	private String topicsPath() {
		return "/api/admin/sites/news/topics";
	}
}
