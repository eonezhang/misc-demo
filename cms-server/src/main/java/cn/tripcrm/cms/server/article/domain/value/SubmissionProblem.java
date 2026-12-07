package cn.tripcrm.cms.server.article.domain.value;

/**
 * 提审被拒的一项原因：字段、机器可读的规则码，以及该规则需要指出的媒体或上限。
 * 多项问题一次全部返回，编辑者不用逐条试错。
 */
public record SubmissionProblem(String field, String code, Long mediaId, Integer limit) {

	public static SubmissionProblem field(String field, String code) {
		return new SubmissionProblem(field, code, null, null);
	}

	public static SubmissionProblem media(Long mediaId) {
		return new SubmissionProblem("bodyMedia", "MEDIA_NOT_FOUND", mediaId, null);
	}

	public static SubmissionProblem tagLimit(int limit) {
		return new SubmissionProblem("tags", "TAG_LIMIT_EXCEEDED", null, limit);
	}
}
