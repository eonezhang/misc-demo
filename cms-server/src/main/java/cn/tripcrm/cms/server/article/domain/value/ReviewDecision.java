package cn.tripcrm.cms.server.article.domain.value;

import java.time.Instant;
import java.util.Objects;

/**
 * 审核裁决领域命令（sealed）：认可（可选携带预约发布时刻）或打回（必须携带打回理由）。
 */
public sealed interface ReviewDecision permits ReviewDecision.Approve, ReviewDecision.Reject {

	record Approve(Instant publishAt) implements ReviewDecision {
	}

	record Reject(ReviewReason reason) implements ReviewDecision {
		public Reject {
			Objects.requireNonNull(reason, "reason");
		}
	}
}
