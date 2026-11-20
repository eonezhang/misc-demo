package cn.tripcrm.cms.server.article.application;

import java.util.List;

/** 提审的硬校验未通过：所有问题一次返回，提审因此被拒且内容仍留在草稿。 */
public class ArticleSubmissionRejectedException extends RuntimeException {

	private final List<SubmissionProblem> problems;

	public ArticleSubmissionRejectedException(List<SubmissionProblem> problems) {
		super("submission rejected for " + problems.size() + " reason(s)");
		this.problems = List.copyOf(problems);
	}

	public List<SubmissionProblem> problems() {
		return problems;
	}
}
