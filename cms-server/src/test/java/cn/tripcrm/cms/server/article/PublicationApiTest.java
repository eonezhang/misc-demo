package cn.tripcrm.cms.server.article;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 10 验收项（HTTP 主接缝）：认可即上线与线上版本冻结、按 slug 的前台详情、
 * media:// 占位替换（含前缀缺失时的 WARN）、SUBSCRIBED 的后端遮蔽与阅读计数、
 * 已上线文章的再次编辑、撤回（权限/理由/留痕/必须重新过审）、软删、
 * 换栏目不断链、停用栏目仍可读、有文章栏目禁止删除、停用站点整体 404。
 */
class PublicationApiTest extends HttpApiSeamTest {

	private static final String NEWS = "pub-news";
	private static final String ADMIN = "pub-admin";
	private static final String EDITOR = "pub-editor";
	private static final String AUDITOR = "pub-auditor";
	private static final String MEMBER_PASSWORD = "MemberPassword123";
	private static final String MEDIA_PREFIX = "https://cdn.example.test/media";

	@Autowired
	private PasswordHasher passwordHasher;

    @Test
    void previewResolvesMediaUrlsLikePublishing() throws Exception {
        createSite(NEWS, "Publication Site");
        addMember(NEWS, ADMIN, "ADMIN");
        addMember(NEWS, EDITOR, "EDITOR");
        configureMediaPrefix(NEWS);
        Media image = insertMedia(NEWS, "png", "cover.png");

        login(EDITOR);
        HttpResponse<String> response = postJson("/api/admin/sites/" + NEWS + "/articles/preview",
                json(Map.of("bodyMarkdown", "![Map](media://" + image.id() + ")")));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat((String) jsonOf(response).get("html"))
                .contains("src=\"" + MEDIA_PREFIX + "/" + image.relativeAddress() + "\"")
                .doesNotContain("media://");
    }

	@Test
	void approvingFreezesTheRevisionAndThePublicReadsItWithResolvedMediaUrls() throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");
		configureMediaPrefix(NEWS);
		Media image = insertMedia(NEWS, "png", "cover.png");
		Media video = insertMedia(NEWS, "mp4", "clip.mp4");

		Map<String, Object> draft = draft("First post", "first-post", "The summary", columnId,
				"![Map](media://" + image.id() + ")\n\n:::video{" + video.id() + "}:::");
		draft.put("coverMediaId", image.id());
		draft.put("tagNames", List.of("Travel"));
		long articleId = createDraft(EDITOR, draft);

		assertThat(publicArticle("first-post").statusCode()).as("草稿对前台一律 404").isEqualTo(404);
		assertThat(jsonOf(publicArticle("first-post"))).containsEntry("code", "ARTICLE_NOT_FOUND");

		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 1, "note", "Ready"))).statusCode()).isEqualTo(200);
		assertThat(publicArticle("first-post").statusCode()).as("待审内容对前台 404").isEqualTo(404);

		login(AUDITOR);
		HttpResponse<String> approved = postJson(reviewPath(articleId),
				json(Map.of("expectedVersion", 2, "decision", "APPROVE")));
		assertThat(approved.statusCode()).isEqualTo(200);
		assertThat(jsonOf(approved)).containsEntry("reviewState", "APPROVED")
				.containsEntry("publicationState", "PUBLISHED")
				.containsEntry("hasActiveRevision", false)
				.containsEntry("slugImmutable", true)
				.containsEntry("coverMediaUrl", MEDIA_PREFIX + "/" + image.relativeAddress())
				.containsEntry("version", 3);

		Map<String, Object> frozen = jdbc.queryForMap(
				"select pv.body_markdown, pv.body_html, r.body_markdown as revision_markdown,"
						+ " r.body_html as revision_html from published_version pv"
						+ " join article_revision r on r.id = pv.revision_id where pv.article_id = ?",
				articleId);
		assertThat(frozen.get("body_markdown")).as("线上版本的 Markdown 与来源 Revision 完全一致")
				.isEqualTo(frozen.get("revision_markdown"));
		assertThat(frozen.get("body_html")).as("线上版本的 HTML 与来源 Revision 完全一致")
				.isEqualTo(frozen.get("revision_html"));

		HttpResponse<String> published = publicArticle("first-post");
		assertThat(published.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(published);
		assertThat(body).containsEntry("title", "First post")
				.containsEntry("summary", "The summary")
				.containsEntry("preview", "The summary")
				.containsEntry("accessPolicy", "FREE")
				.containsEntry("columnCode", "news")
				.containsEntry("columnName", "News")
				.containsEntry("views", 1)
				.containsEntry("coverMediaUrl", MEDIA_PREFIX + "/" + image.relativeAddress());
		assertThat(body.get("publishedAt")).isNotNull();
		assertThat(tagsOf(body)).singleElement()
				.satisfies(tag -> assertThat(tag).containsEntry("name", "Travel"));

		String html = (String) body.get("bodyHtml");
		String markdown = (String) body.get("bodyMarkdown");
		assertThat(html).contains("src=\"" + MEDIA_PREFIX + "/" + image.relativeAddress() + "\"")
				.contains("src=\"" + MEDIA_PREFIX + "/" + video.relativeAddress() + "\"")
				.doesNotContain("media://");
		assertThat(markdown).contains(MEDIA_PREFIX + "/" + image.relativeAddress())
				.doesNotContain("media://");

		assertThat(jsonOf(publicArticle("first-post"))).as("连续两次读正文产生两次计数")
				.containsEntry("views", 2);

		login(AUDITOR);
		assertThat(get(articlePath(articleId)).statusCode()).isEqualTo(200);
		assertThat(jsonOf(publicArticle("first-post")))
				.as("后台送审详情的读取不计数").containsEntry("views", 3);
	}

	@Test
	void subscribedContentIsMaskedOnTheServerAndMaskedReadsDoNotCount() throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");
		Map<String, Object> draft = draft("Premium", "premium-post", "Only the summary", columnId,
				"The secret body");
		draft.put("accessPolicy", "SUBSCRIBED");
		long articleId = createDraft(EDITOR, draft);
		submitAndApprove(articleId);

		HttpResponse<String> masked = publicArticle("premium-post");
		assertThat(masked.statusCode()).isEqualTo(200);
		Map<String, Object> body = jsonOf(masked);
		assertThat(body).doesNotContainKey("bodyHtml").doesNotContainKey("bodyMarkdown");
		assertThat(body).containsEntry("title", "Premium")
				.containsEntry("summary", "Only the summary")
				.containsEntry("preview", "Only the summary")
				.containsEntry("accessPolicy", "SUBSCRIBED")
				.containsEntry("views", 0);
		assertThat(masked.body()).doesNotContain("The secret body");

		assertThat(jsonOf(publicArticle("premium-post"))).as("被遮蔽的访问不计数")
				.containsEntry("views", 0);

		login(AUDITOR);
		assertThat(get(articlePath(articleId)).statusCode()).isEqualTo(200);
		assertThat(jsonOf(publicArticle("premium-post")))
				.as("后台读取同样不计数").containsEntry("views", 0);
	}

	@Test
	void onlyPublishedContentIsReachableAndEditingKeepsTheOldLiveContentUntilReapproval()
			throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");
		long articleId = createDraft(EDITOR, draft("Alpha", "alpha-post", "Alpha summary", columnId,
				"Alpha body"));

		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 1))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		assertThat(postJson(reviewPath(articleId), json(Map.of("expectedVersion", 2,
				"decision", "REJECT", "reason", "Not yet"))).statusCode()).isEqualTo(200);
		assertThat(publicArticle("alpha-post").statusCode()).as("被打回的内容对前台 404").isEqualTo(404);

		login(EDITOR);
		assertThat(putJson(articlePath(articleId), updateJson(3, "Alpha", "alpha-post", columnId,
				"Alpha body")).statusCode()).isEqualTo(200);
		submitAndApprove(articleId, 4);
		assertThat((String) jsonOf(publicArticle("alpha-post")).get("bodyHtml"))
				.contains("Alpha body");

		login(EDITOR);
		HttpResponse<String> edited = putJson(articlePath(articleId), updateJson(6, "Alpha revised",
				"alpha-post", columnId, "Alpha revised body"));
		assertThat(edited.statusCode()).isEqualTo(200);
		assertThat(jsonOf(edited)).containsEntry("publicationState", "PUBLISHED")
				.containsEntry("reviewState", "DRAFT");
		Map<String, Object> stillOld = jsonOf(publicArticle("alpha-post"));
		assertThat((String) stillOld.get("bodyHtml")).as("再次过审前读者读到的仍是旧内容")
				.contains("Alpha body").doesNotContain("Alpha revised body");

		HttpResponse<String> editedAgain = putJson(articlePath(articleId), updateJson(7, "Alpha revised again",
				"alpha-post", columnId, "Alpha revised again body"));
		assertThat(editedAgain.statusCode()).as("已发布文章的活动 Revision 可以连续保存").isEqualTo(200);
		assertThat(jsonOf(editedAgain)).containsEntry("version", 8)
				.containsEntry("reviewState", "DRAFT");
		assertThat((String) jsonOf(publicArticle("alpha-post")).get("bodyHtml"))
				.as("连续保存期间前台仍只看到旧线上版本")
				.contains("Alpha body").doesNotContain("Alpha revised again body");

		submitAndApprove(articleId, 8);
		assertThat((String) jsonOf(publicArticle("alpha-post")).get("bodyHtml"))
				.contains("Alpha revised again body");
		assertThat(jdbc.queryForObject("select count(*) from published_version where article_id = ?",
				Integer.class, articleId)).as("只保留当前版本与一份历史快照").isEqualTo(2);
		assertThat(jdbc.queryForObject("select count(*) from published_version"
				+ " where article_id = ? and superseded_at is null", Integer.class, articleId)).isEqualTo(1);
	}

	@Test
	void slugOfAPublishedArticleIsImmutableAndCannotBeChanged() throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");
		long articleId = createDraft(EDITOR, draft("Slug Post", "slug-fixed", "Summary", columnId, "Body"));
		submitAndApprove(articleId);  // → v3，PUBLISHED + APPROVED

		// 改 slug 到不同的值 → 409 PUBLISHED_ARTICLE_SLUG_IMMUTABLE
		login(EDITOR);
		HttpResponse<String> refused = putJson(articlePath(articleId),
				updateJson(3, "Slug Post", "slug-changed", columnId, "Body"));
		assertThat(refused.statusCode()).as("已上线文章不允许修改 slug").isEqualTo(409);
		Map<String, Object> error = jsonOf(refused);
		assertThat(error).containsEntry("code", "PUBLISHED_ARTICLE_SLUG_IMMUTABLE");
		assertThat(error.get("errors").toString())
				.contains("slug").contains("PUBLISHED_ARTICLE_SLUG_IMMUTABLE");

		// 保留原 slug → 编辑应正常通过，开启新的活动 Revision
		HttpResponse<String> accepted = putJson(articlePath(articleId),
				updateJson(3, "Slug Post", "slug-fixed", columnId, "Updated body"));
		assertThat(accepted.statusCode()).as("保留原 slug 的编辑允许通过").isEqualTo(200);
		assertThat(jsonOf(accepted)).containsEntry("reviewState", "DRAFT")
				.containsEntry("publicationState", "PUBLISHED")
				.containsEntry("hasActiveRevision", true)
				.containsEntry("slugImmutable", true);

		// 第二次继续编辑活动草稿时修改 slug 同样被拒绝
		HttpResponse<String> secondRefused = putJson(articlePath(articleId),
				updateJson(4, "Slug Post", "slug-changed-again", columnId, "Updated body 2"));
		assertThat(secondRefused.statusCode()).as("活动 Revision 连续编辑期间同样不允许改写已上线 slug").isEqualTo(409);
		assertThat(jsonOf(secondRefused)).containsEntry("code", "PUBLISHED_ARTICLE_SLUG_IMMUTABLE");
	}

	@Test
	void pruningAnOldPublishedVersionCleansItsVestigialTagRows() throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");

		Map<String, Object> draft = draft("Tagged", "tagged-post", "Tagged summary", columnId,
				"Tagged body");
		draft.put("tagNames", List.of("Travel"));
		long articleId = createDraft(EDITOR, draft);

		submitAndApprove(articleId);
		login(EDITOR);
		assertThat(putJson(articlePath(articleId),
				updateJson(3, "Tagged", "tagged-post", columnId, "Tagged body 2")).statusCode()).isEqualTo(200);
		submitAndApprove(articleId, 4);

		Long supersededId = jdbc.queryForObject(
				"select id from published_version where article_id = ? and superseded_at is not null",
				Long.class, articleId);
		Long currentId = jdbc.queryForObject(
				"select id from published_version where article_id = ? and superseded_at is null",
				Long.class, articleId);

		// 方法级 schema 由 LIKE ... INCLUDING ALL 克隆，不带外键；按生产语义重建 NO ACTION 约束。
		jdbc.execute("alter table published_version_tag drop constraint if exists fk_published_version_tag_version");
		jdbc.execute("alter table published_version_tag add constraint fk_published_version_tag_version"
				+ " foreign key (published_version_id) references published_version (id)");

		// 每次发布都会为线上版本冻结一份标签镜像：两次发布后两份版本各有一行。
		assertThat(jdbc.queryForObject("select count(*) from published_version_tag", Integer.class))
				.isEqualTo(2);

		// 第三次发布：裁剪最旧的历史版本，子行必须先于父行删除。
		login(EDITOR);
		assertThat(putJson(articlePath(articleId),
				updateJson(6, "Tagged", "tagged-post", columnId, "Tagged body 3")).statusCode()).isEqualTo(200);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 7))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		HttpResponse<String> thirdApproval = postJson(reviewPath(articleId),
				json(Map.of("expectedVersion", 8, "decision", "APPROVE")));
		assertThat(thirdApproval.statusCode()).as("裁剪历史版本不得触发 FK 冲突").isEqualTo(200);

		assertThat(jdbc.queryForObject("select count(*) from published_version where article_id = ?",
				Integer.class, articleId)).as("只保留当前版本与一份历史快照").isEqualTo(2);
		assertThat(jdbc.queryForObject("select count(*) from published_version"
				+ " where article_id = ? and superseded_at is null", Integer.class, articleId)).isEqualTo(1);
		assertThat(jdbc.queryForObject(
				"select count(*) from published_version_tag where published_version_id = ?",
				Integer.class, supersededId)).as("被裁剪版本的遗留子行应被清理").isZero();
		assertThat(jdbc.queryForObject(
				"select count(*) from published_version_tag where published_version_id = ?",
				Integer.class, currentId)).as("保留版本的子行不应被误删").isEqualTo(1);
	}

	@Test
	void withdrawingNeedsThePermissionAReasonAndAFreshReviewBeforeGoingLiveAgain() throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");
		long articleId = createDraft(EDITOR, draft("Live", "live-post", "Live summary", columnId,
				"Live body"));
		submitAndApprove(articleId);

		login(EDITOR);
		assertThat(postJson(withdrawalPath(articleId), json(Map.of("expectedVersion", 3,
				"reason", "not mine"))).statusCode()).as("EDITOR 不持 article:withdraw").isEqualTo(403);

		login(AUDITOR);
		HttpResponse<String> noReason = postJson(withdrawalPath(articleId),
				json(Map.of("expectedVersion", 3)));
		assertThat(noReason.statusCode()).as("撤回必须写理由").isEqualTo(400);
		assertThat(jsonOf(noReason).get("errors").toString()).contains("REASON_REQUIRED");

		HttpResponse<String> withdrawn = postJson(withdrawalPath(articleId), json(Map.of(
				"expectedVersion", 3, "reason", "Unsupported claim in paragraph two")));
		assertThat(withdrawn.statusCode()).isEqualTo(200);
		assertThat(jsonOf(withdrawn)).containsEntry("publicationState", "WITHDRAWN")
				.containsEntry("reviewState", "DRAFT").containsEntry("version", 4);
		assertThat(publicArticle("live-post").statusCode()).as("撤回后该 slug 立即 404").isEqualTo(404);
		assertThat(postJson(withdrawalPath(articleId), json(Map.of("expectedVersion", 4,
				"reason", "Twice"))).statusCode()).as("已撤回的内容不能再次撤回").isEqualTo(409);

		login(EDITOR);
		HttpResponse<String> withdrawnSlugChange = putJson(articlePath(articleId),
				updateJson(4, "Live", "different-after-withdrawal", columnId, "Body"));
		assertThat(withdrawnSlugChange.statusCode()).as("曾经上线后即使撤回也不能改写永久链接")
				.isEqualTo(409);
		assertThat(jsonOf(withdrawnSlugChange)).containsEntry("code", "PUBLISHED_ARTICLE_SLUG_IMMUTABLE");
		login(AUDITOR);

		List<Map<String, Object>> records = jsonArrayOf(get(reviewPath(articleId)));
		assertThat(records).extracting(record -> record.get("conclusion"))
				.containsExactly("WITHDRAW", "APPROVE");
		assertThat(records.get(0)).containsEntry("reason", "Unsupported claim in paragraph two");

		HttpResponse<String> premature = postJson(reviewPath(articleId),
				json(Map.of("expectedVersion", 4, "decision", "APPROVE")));
		assertThat(premature.statusCode()).as("已撤回内容不能复用曾经通过").isEqualTo(409);
		assertThat(jsonOf(premature)).containsEntry("code", "ARTICLE_REVIEW_STATE_CONFLICT");

		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 4))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		assertThat(postJson(reviewPath(articleId), json(Map.of("expectedVersion", 5,
				"decision", "APPROVE"))).statusCode()).isEqualTo(200);
		assertThat(publicArticle("live-post").statusCode()).isEqualTo(200);
	}

	@Test
	void withdrawingContentThatIsNotPublishedIsRejectedWithoutAnyRecord() throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");
		long articleId = createDraft(EDITOR, draft("Not live", "not-live-post", "Summary", columnId,
				"Body"));

		login(AUDITOR);
		HttpResponse<String> draftWithdraw = postJson(withdrawalPath(articleId),
				json(Map.of("expectedVersion", 1, "reason", "Not live yet")));
		assertThat(draftWithdraw.statusCode()).as("未上线的草稿不能撤回").isEqualTo(409);
		assertThat(jsonOf(draftWithdraw)).containsEntry("code", "ARTICLE_PUBLICATION_STATE_CONFLICT")
				.containsEntry("publicationState", "NOT_PUBLISHED");

		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 1))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		HttpResponse<String> reviewWithdraw = postJson(withdrawalPath(articleId),
				json(Map.of("expectedVersion", 2, "reason", "Still not live")));
		assertThat(reviewWithdraw.statusCode()).as("待审内容也不能撤回").isEqualTo(409);
		assertThat(jsonOf(reviewWithdraw)).containsEntry("code", "ARTICLE_PUBLICATION_STATE_CONFLICT");

		assertThat(jsonArrayOf(get(reviewPath(articleId))))
				.as("被拒的撤回不写任何审核留痕").isEmpty();
		assertThat(jsonOf(get(articlePath(articleId))))
				.as("被拒的撤回不改变版本").containsEntry("version", 2);
	}

	@Test
	void deletingIsForbiddenWhileLiveOrApprovedAndSoftDeletesOnlyAfterWithdrawal() throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");
		long articleId = createDraft(EDITOR, draft("Delete me", "delete-me", "Delete summary", columnId,
				"Body"));
		submitAndApprove(articleId);

		login(ADMIN);
		HttpResponse<String> refused = delete(articlePath(articleId));
		assertThat(refused.statusCode()).as("在线内容禁止直接删除").isEqualTo(409);
		assertThat(jsonOf(refused)).containsEntry("code", "ARTICLE_DELETE_REQUIRES_WITHDRAWAL");

		login(EDITOR);
		assertThat(delete(articlePath(articleId)).statusCode()).as("EDITOR 不持 article:delete")
				.isEqualTo(403);
		login(AUDITOR);
		assertThat(delete(articlePath(articleId)).statusCode()).as("AUDITOR 不持 article:delete")
				.isEqualTo(403);

		login(ADMIN);
		assertThat(postJson(withdrawalPath(articleId), json(Map.of("expectedVersion", 3,
				"reason", "Retiring this story"))).statusCode()).isEqualTo(200);
		assertThat(delete(articlePath(articleId)).statusCode()).isEqualTo(204);
		assertThat(get(articlePath(articleId)).statusCode()).as("软删后后台也读不到").isEqualTo(404);
		assertThat(publicArticle("delete-me").statusCode()).isEqualTo(404);

		long reused = createDraft(EDITOR, draft("Reused slug", "delete-me", "New summary", columnId,
				"New body"));
		assertThat(reused).isPositive();

		long plainDraft = createDraft(EDITOR, draft("Plain draft", "plain-draft", "Draft summary",
				columnId, "Draft body"));
		login(ADMIN);
		assertThat(delete(articlePath(plainDraft)).statusCode())
				.as("从未上线的草稿可以直接软删").isEqualTo(204);
	}

	@Test
	void aMissingMediaPrefixKeepsThePlaceholdersAndLogsOneWarning() throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long columnId = createColumn(NEWS, "news", "News");
		Media image = insertMedia(NEWS, "png", "unprefixed.png");
		long articleId = createDraft(EDITOR, draft("Broken image", "broken-image", "Summary", columnId,
				"![Map](media://" + image.id() + ")"));
		submitAndApprove(articleId);

		Logger logger = (Logger) LoggerFactory.getLogger(PublicMediaUrls.class);
		ListAppender<ILoggingEvent> appender = new ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		try {
			HttpResponse<String> response = publicArticle("broken-image");
			assertThat(response.statusCode()).as("前缀缺失不返回错误").isEqualTo(200);
			Map<String, Object> body = jsonOf(response);
			assertThat((String) body.get("bodyHtml")).contains("media://" + image.id());
			assertThat((String) body.get("bodyMarkdown")).contains("media://" + image.id());
			assertThat(appender.list).filteredOn(event -> event.getLevel() == Level.WARN)
					.hasSize(1);
		} finally {
			logger.detachAppender(appender);
		}
	}

	@Test
	void movingColumnsKeepsTheLinkDisabledColumnsStayReadableAndNonEmptyColumnsCannotBeDeleted()
			throws Exception {
		createSite(NEWS, "Publication Site");
		addMember(NEWS, ADMIN, "ADMIN");
		addMember(NEWS, EDITOR, "EDITOR");
		addMember(NEWS, AUDITOR, "AUDITOR");
		long newsId = createColumn(NEWS, "news", "News");
		long travelId = createColumn(NEWS, "travel", "Travel");
		long articleId = createDraft(EDITOR, draft("Movable", "movable-post", "Summary", newsId,
				"Body"));
		submitAndApprove(articleId);
		assertThat(jsonOf(publicArticle("movable-post"))).containsEntry("columnCode", "news");

		login(EDITOR);
		assertThat(putJson(articlePath(articleId), updateJson(3, "Movable", "movable-post", travelId,
				"Body")).statusCode()).isEqualTo(200);
		HttpResponse<String> moved = publicArticle("movable-post");
		assertThat(moved.statusCode()).as("换栏目不改变链接").isEqualTo(200);
		assertThat(jsonOf(moved)).containsEntry("columnCode", "travel");

		login(ADMIN);
		assertThat(putJson("/api/admin/sites/" + NEWS + "/columns/" + travelId,
				json(Map.of("expectedVersion", 1, "code", "travel", "name", "Travel",
						"sortOrder", 0, "enabled", false))).statusCode()).isEqualTo(200);
		assertThat(publicArticle("movable-post").statusCode())
				.as("停用栏目后其下文章仍可读").isEqualTo(200);
		assertThat(jsonArrayOf(get("/api/public/sites/" + NEWS + "/navigation")))
				.extracting(node -> node.get("code")).doesNotContain("travel");

		HttpResponse<String> columnDelete = delete("/api/admin/sites/" + NEWS + "/columns/" + travelId);
		assertThat(columnDelete.statusCode()).as("有文章的栏目禁止删除").isEqualTo(409);
		assertThat(jsonOf(columnDelete)).containsEntry("code", "COLUMN_HAS_ARTICLES");
		assertThat(delete("/api/admin/sites/" + NEWS + "/columns/" + newsId).statusCode())
				.as("空栏目仍可物理删除").isEqualTo(204);

		loginAsSuperAdmin();
		assertThat(patchJson("/api/admin/sites/" + NEWS, "{\"enabled\":false}").statusCode())
				.isEqualTo(200);
		assertThat(publicArticle("movable-post").statusCode())
				.as("站点停用后此前可读的文章也 404").isEqualTo(404);
		assertThat(jsonOf(publicArticle("movable-post"))).containsEntry("code", "SITE_NOT_FOUND");
		assertThat(get("/api/public/sites/" + NEWS + "/navigation").statusCode()).isEqualTo(404);
	}

	// ---- helpers ----

	private void createSite(String code, String name) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		Map<String, Object> payload = Map.of("siteCode", code, "name", name);
		assertThat(postJson("/api/admin/sites", json(payload)).statusCode()).isEqualTo(201);
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}

	private void addMember(String siteCode, String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now())", username, passwordHasher.hash(MEMBER_PASSWORD));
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

	private long createColumn(String siteCode, String code, String name)
			throws IOException, InterruptedException {
		login(ADMIN);
		Map<String, Object> payload = Map.of("code", code, "name", name, "sortOrder", 10);
		HttpResponse<String> created = postJson("/api/admin/sites/" + siteCode + "/columns", json(payload));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	private void configureMediaPrefix(String siteCode) throws IOException, InterruptedException {
		login(ADMIN);
		Map<String, Object> payload = Map.of("expectedVersion", 0, "value", MEDIA_PREFIX);
		assertThat(putJson("/api/admin/sites/" + siteCode + "/config/mediaAccessPrefix", json(payload))
				.statusCode()).isEqualTo(200);
	}

	/** 新建草稿的公共字段；accessPolicy 由调用方决定，默认 FREE 由领域兜底。 */
	private Map<String, Object> draft(String title, String slug, String summary, long columnId, String body) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("title", title);
		payload.put("slug", slug);
		payload.put("summary", summary);
		payload.put("columnId", columnId);
		payload.put("bodyMarkdown", body);
		payload.put("accessPolicy", "FREE");
		return payload;
	}

	private long createDraft(String username, Map<String, Object> payload)
			throws IOException, InterruptedException {
		login(username);
		HttpResponse<String> created = postJson("/api/admin/sites/" + NEWS + "/articles", json(payload));
		assertThat(created.statusCode()).isEqualTo(201);
		return ((Number) jsonOf(created).get("id")).longValue();
	}

	/** 一份刚从版本 1 开始的新草稿：提交到版本 2，认可到版本 3。 */
	private void submitAndApprove(long articleId) throws IOException, InterruptedException {
		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", 1))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		assertThat(postJson(reviewPath(articleId),
				json(Map.of("expectedVersion", 2, "decision", "APPROVE"))).statusCode()).isEqualTo(200);
	}

	/** 从调用方给出的版本线上再走一次提审 + 认可。 */
	private void submitAndApprove(long articleId, long expectedVersion) throws IOException, InterruptedException {
		login(EDITOR);
		assertThat(postJson(articlePath(articleId) + "/submission",
				json(Map.of("expectedVersion", expectedVersion))).statusCode()).isEqualTo(200);
		login(AUDITOR);
		assertThat(postJson(reviewPath(articleId), json(Map.of("expectedVersion", expectedVersion + 1,
				"decision", "APPROVE"))).statusCode()).isEqualTo(200);
	}

	private String updateJson(long expectedVersion, String title, String slug, long columnId, String body) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("expectedVersion", expectedVersion);
		payload.put("title", title);
		payload.put("slug", slug);
		payload.put("columnId", columnId);
		payload.put("summary", "Summary");
		payload.put("bodyMarkdown", body);
		return json(payload);
	}

	private HttpResponse<String> publicArticle(String slug) throws IOException, InterruptedException {
		return get("/api/public/sites/" + NEWS + "/articles/" + slug);
	}

	private String articlePath(long articleId) {
		return "/api/admin/sites/" + NEWS + "/articles/" + articleId;
	}

	private String reviewPath(long articleId) {
		return articlePath(articleId) + "/reviews";
	}

	private String withdrawalPath(long articleId) {
		return articlePath(articleId) + "/withdrawal";
	}

	private Media insertMedia(String siteCode, String type, String filename) {
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long uploader = jdbc.queryForObject("select min(id) from staff_account", Long.class);
		String relative = siteCode + "/2026/01/" + filename;
		Long id = jdbc.queryForObject("insert into media_asset (site_id, type, original_filename,"
				+ " relative_address, thumbnail_relative_address, size_bytes, uploader_id, uploaded_at)"
				+ " values (?, ?, ?, ?, ?, 128, ?, now()) returning id", Long.class,
				siteId, type.toUpperCase(java.util.Locale.ROOT), filename, relative,
				type.equals("png") ? relative + "-thumb.jpg" : null, uploader);
		return new Media(id, relative);
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> tagsOf(Map<String, Object> article) {
		return (List<Map<String, Object>>) article.get("tags");
	}

	private String json(Map<String, Object> payload) {
		try {
			return new ObjectMapper().writeValueAsString(payload);
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}

	private record Media(Long id, String relativeAddress) {
	}
}
