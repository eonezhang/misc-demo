package cn.tripcrm.cms.server.article.domain.query;

import cn.tripcrm.cms.server.article.domain.value.ReviewState;
import java.util.Objects;

/** 审核队列的一次查询：状态（默认待审）、白名单字段与方向。分页在仓储调用处。 */
public record ReviewQueueCriteria(ReviewState state, ReviewQueueSort sort, boolean ascending) {

	public ReviewQueueCriteria {
		Objects.requireNonNull(state, "state");
		Objects.requireNonNull(sort, "sort");
	}
}
