package cn.tripcrm.cms.server.article.domain;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.value.SubmissionProblem;
import cn.tripcrm.cms.server.article.domain.value.TagLimit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 提审就绪性领域策略：汇总栏目必填、正文引用媒体存在性与标签数量上限三类前置条件，
 * 确保审核人看到的是可上线内容。
 */
public final class SubmissionReadiness {

	private SubmissionReadiness() {
	}

	public static List<SubmissionProblem> evaluate(Article article, Collection<Long> missingMediaIds,
			int attachedTagCount, TagLimit tagLimit) {
		List<SubmissionProblem> problems = new ArrayList<>();
		if (article.columnId() == null) {
			problems.add(SubmissionProblem.field("columnId", "COLUMN_REQUIRED"));
		}
		for (Long mediaId : missingMediaIds) {
			problems.add(SubmissionProblem.media(mediaId));
		}
		if (tagLimit.exceededBy(attachedTagCount)) {
			problems.add(SubmissionProblem.tagLimit(tagLimit.maxTags()));
		}
		return List.copyOf(problems);
	}
}
