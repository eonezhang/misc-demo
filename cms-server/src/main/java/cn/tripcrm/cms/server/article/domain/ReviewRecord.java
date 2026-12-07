package cn.tripcrm.cms.server.article.domain;

import cn.tripcrm.cms.server.article.domain.value.ReviewConclusion;
import java.time.Instant;

/**
 * 一次审核动作的留痕（GLOSSARY: ReviewRecord）：谁审的、何时、结论、理由，
 * 以及被审那次提交的说明快照。只增不改；提交说明做快照是因为 Revision 上下一次提交会覆盖它。
 */
public record ReviewRecord(Long id, Long siteId, Long articleId, Long revisionId, long reviewerId,
		ReviewConclusion conclusion, String reason, String submissionNote, Instant reviewedAt) {
}
