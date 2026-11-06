package cn.tripcrm.cms.server.domain.article;

/**
 * 自审自批禁令：同一账号不能审核自己提交的那份内容。
 * 这是领域不变式，角色到权限映射怎么改都不影响它（ADR-0002 允许超管扩权，但不允许自审自批）。
 */
public class SelfReviewForbiddenException extends RuntimeException {

	public SelfReviewForbiddenException() {
		super("a staff account cannot review content it submitted for review");
	}
}
