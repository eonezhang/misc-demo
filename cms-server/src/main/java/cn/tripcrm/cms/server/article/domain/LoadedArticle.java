package cn.tripcrm.cms.server.article.domain;

import cn.tripcrm.cms.server.article.domain.PublishedVersion;
import cn.tripcrm.cms.server.article.domain.value.ScheduledPublication;
import cn.tripcrm.cms.server.article.domain.value.ReviewConclusion;
import cn.tripcrm.cms.server.article.domain.value.ReviewReason;
import cn.tripcrm.cms.server.article.domain.ReviewRecord;
import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.article.domain.value.ReviewState;
import java.time.Instant;
import java.util.Objects;

/**
 * 文章聚合根与它当前承载编辑/审核生命周期的 {@link Revision} 深模块。
 *
 * <p>所有同时推进 {@link Article} 与 {@link Revision} 版本或生成 {@link PublishedVersion}、
 * {@link ReviewRecord} 的跨实体不变式都在这里原子完成，避免应用层分步拼装导致版本号或
 * {@code active} 状态漂移。
 */
public record LoadedArticle(Article article, Revision revision) {

	public LoadedArticle {
		Objects.requireNonNull(article, "article");
		Objects.requireNonNull(revision, "revision");
	}

	/** 新建初始草稿：线上状态为未上线，携带首份活动草稿 Revision。 */
	public static LoadedArticle createDraft(Long siteId, String slug, Long columnId, ArticleContent content,
			long authorId, Instant createdAt) {
		return new LoadedArticle(Article.create(siteId, slug, columnId, authorId, createdAt),
				Revision.create(siteId, content, authorId, createdAt));
	}

	public boolean ownedBy(long actorId) {
		return article.ownedBy(actorId);
	}

	/** 线上内容已生效且没有挂起的新修订：再次编辑必须新建活动 Revision 而非覆写已生效快照。 */
	public boolean liveFrozen() {
		return article.liveFrozen(revision);
	}

	/** 是否存在尚未成为线上版本的活动 Revision（草稿、待审、被打回或已批准待预约生效）。 */
	public boolean hasActiveRevision() {
		return revision.active()
				&& !(revision.reviewState() == ReviewState.APPROVED && revision.publishAt() == null);
	}

	public boolean slugImmutable() {
		return article.slugImmutable();
	}

	public boolean readyForScheduledPublication() {
		return revision.reviewState() == ReviewState.APPROVED;
	}

	/**
	 * 编辑保存：若当前处于线上冻结态则原子创建新一轮活动草稿 Revision；
	 * 否则在当前活动草稿/打回 Revision 上推进版本。省略 slug 表示保留现有永久链接。
	 */
	public EditOutcome edit(String requestedSlug, Long columnId, ArticleContent content, long expectedVersion,
			long editorId, Instant editedAt) {
		article.requireSlugMutable(requestedSlug);
		if (liveFrozen()) {
			Article.LiveEdit liveEdit = article.beginEditingWhileLive(columnId, content, expectedVersion,
					editorId, editedAt);
			return new EditOutcome(new LoadedArticle(liveEdit.article(), liveEdit.revision()), true);
		}
		String effectiveSlug = requestedSlug == null ? article.slug() : requestedSlug;
		Article revisedArticle = article.revise(effectiveSlug, columnId, expectedVersion, editorId, editedAt);
		Revision revisedRevision = revision.revise(content, expectedVersion, editorId, editedAt);
		return new EditOutcome(new LoadedArticle(revisedArticle, revisedRevision), false);
	}

	/** 提审：先由 Revision 校验审核阶段与版本（确保重复提审回 409），再同步推进聚合版本。 */
	public LoadedArticle submit(String note, long expectedVersion, long submitterId, Instant submittedAt) {
		Revision submitted = revision.submit(note, expectedVersion, submitterId, submittedAt);
		Article advanced = article.advanceVersion(expectedVersion, submitterId, submittedAt);
		return new LoadedArticle(advanced, submitted);
	}

	/** 撤回待审提交：退回草稿并清空当次提审说明，不产生审核结论留痕。 */
	public LoadedArticle withdrawSubmission(long expectedVersion, long actorId, Instant withdrawnAt) {
		Article advanced = article.advanceVersion(expectedVersion, actorId, withdrawnAt);
		Revision withdrawn = revision.withdrawSubmission(expectedVersion, actorId, withdrawnAt);
		return new LoadedArticle(advanced, withdrawn);
	}

	/**
	 * 审核认可（ADR-0002）：无预约时间时立即推进为已上线、将当前 Revision 归档为非活动并生成冻结的
	 * {@link PublishedVersion}；带预约时间时校验合法窗口并保留活动状态等待轮询触发。
	 */
	public ReviewOutcome approve(Instant requestedPublishAt, long expectedVersion, long reviewerId,
			Instant reviewedAt) {
		article.requireIndependentReviewer(revision, reviewerId);
		LoadedArticle updated;
		PublishedVersion frozen;
		if (requestedPublishAt == null) {
			Article publishedArticle = article.publish(expectedVersion, reviewerId, reviewedAt);
			Revision approvedRevision = revision.approve(null, expectedVersion, reviewerId, reviewedAt);
			updated = new LoadedArticle(publishedArticle, approvedRevision);
			frozen = PublishedVersion.freeze(article.siteId(), article.id(), revision.id(), revision.content(),
					reviewedAt);
		} else {
			ScheduledPublication schedule = ScheduledPublication.withinWindow(requestedPublishAt, reviewedAt);
			Article advancedArticle = article.advanceVersion(expectedVersion, reviewerId, reviewedAt);
			Revision scheduledRevision = revision.approve(schedule.publishAt(), expectedVersion, reviewerId,
					reviewedAt);
			updated = new LoadedArticle(advancedArticle, scheduledRevision);
			frozen = null;
		}
		ReviewRecord record = new ReviewRecord(null, article.siteId(), article.id(), revision.id(), reviewerId,
				ReviewConclusion.APPROVE, null, revision.submissionNote(), reviewedAt);
		return new ReviewOutcome(updated, frozen, record);
	}

	/** 审核打回：校验独立审核人与打回理由，推进双版本并生成 REJECT 留痕。 */
	public ReviewOutcome reject(ReviewReason reason, long expectedVersion, long reviewerId, Instant reviewedAt) {
		Objects.requireNonNull(reason, "reason");
		article.requireIndependentReviewer(revision, reviewerId);
		Article advancedArticle = article.advanceVersion(expectedVersion, reviewerId, reviewedAt);
		Revision rejectedRevision = revision.reject(reason, expectedVersion, reviewerId, reviewedAt);
		ReviewRecord record = new ReviewRecord(null, article.siteId(), article.id(), revision.id(), reviewerId,
				ReviewConclusion.REJECT, reason.value(), revision.submissionNote(), reviewedAt);
		return new ReviewOutcome(new LoadedArticle(advancedArticle, rejectedRevision), null, record);
	}

	/** 撤回已上线文章：线上事实变为 WITHDRAWN，当前 Revision 退回可编辑草稿并记录 WITHDRAW 留痕。 */
	public TransitionWithRecord withdraw(ReviewReason reason, long expectedVersion, long actorId,
			Instant withdrawnAt) {
		Objects.requireNonNull(reason, "reason");
		Article withdrawn = article.withdraw(expectedVersion, actorId, withdrawnAt);
		Revision reopened = revision.reopenAfterWithdrawal(expectedVersion, actorId, withdrawnAt);
		ReviewRecord record = new ReviewRecord(null, article.siteId(), article.id(), revision.id(), actorId,
				ReviewConclusion.WITHDRAW, reason.value(), revision.submissionNote(), withdrawnAt);
		return new TransitionWithRecord(new LoadedArticle(withdrawn, reopened), record);
	}

	/** 人工反悔作废待生效预约：要求当前处于已通过且挂有预约时间，清空预约退回草稿并留痕。 */
	public TransitionWithRecord cancelSchedule(long expectedVersion, long actorId, Instant cancelledAt) {
		revision.requirePendingApprovedSchedule();
		Article advanced = article.advanceVersion(expectedVersion, actorId, cancelledAt);
		Revision voided = revision.voidSchedule(expectedVersion, actorId, cancelledAt);
		ReviewRecord record = new ReviewRecord(null, article.siteId(), article.id(), revision.id(), actorId,
				ReviewConclusion.SCHEDULE_VOIDED, null, revision.submissionNote(), cancelledAt);
		return new TransitionWithRecord(new LoadedArticle(advanced, voided), record);
	}

	/** 轮询到期执行发布（ADR-0006）：将预约 Revision 归档为非活动、冻结线上版本并记录 PUBLISH 留痕。 */
	public ReviewOutcome publishDueSchedule(Instant publishedAt) {
		long expected = article.version();
		long actorId = revision.updatedBy();
		Article publishedArticle = article.publish(expected, actorId, publishedAt);
		Revision publishedRevision = revision.markPublished(expected, actorId, publishedAt);
		PublishedVersion frozen = PublishedVersion.freeze(article.siteId(), article.id(), revision.id(),
				revision.content(), publishedAt);
		ReviewRecord record = new ReviewRecord(null, article.siteId(), article.id(), revision.id(), actorId,
				ReviewConclusion.PUBLISH, null, revision.submissionNote(), publishedAt);
		return new ReviewOutcome(new LoadedArticle(publishedArticle, publishedRevision), frozen, record);
	}

	/** 轮询到期补偿作废（文章已撤回或站点已停用）：清空预约时间、退回草稿并写 SCHEDULE_VOIDED 留痕。 */
	public TransitionWithRecord voidDueSchedule(String reason, Instant voidedAt) {
		long expected = article.version();
		long actorId = revision.updatedBy();
		Article advanced = article.advanceVersion(expected, actorId, voidedAt);
		Revision voided = revision.voidSchedule(expected, actorId, voidedAt);
		ReviewRecord record = new ReviewRecord(null, article.siteId(), article.id(), revision.id(), actorId,
				ReviewConclusion.SCHEDULE_VOIDED, reason, revision.submissionNote(), voidedAt);
		return new TransitionWithRecord(new LoadedArticle(advanced, voided), record);
	}

	/** 软删守卫与终态推进：在线或已通过内容禁止删除，必须先撤回。 */
	public Article softDelete(long actorId, Instant deletedAt) {
		article.requireSoftDeletable(revision);
		return article.softDelete(article.version(), actorId, deletedAt);
	}

	public record EditOutcome(LoadedArticle updated, boolean insertedNewRevision) {
	}

	public record ReviewOutcome(LoadedArticle updated, PublishedVersion publishedVersion, ReviewRecord record) {
	}

	public record TransitionWithRecord(LoadedArticle updated, ReviewRecord record) {
	}
}
