package cn.tripcrm.cms.server.common.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/**
 * 统一错误体的机器可读码：前端按 code 本地化，绝不解析文案。
 */
public enum ApiErrorCode {

	AUTHENTICATION_REQUIRED(HttpStatus.UNAUTHORIZED, "Authentication required",
			"The request needs an authenticated staff account."),
	BAD_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid credentials",
			"The username or password is not acceptable."),
	ACCOUNT_DISABLED(HttpStatus.UNAUTHORIZED, "Account disabled",
			"The staff account has been deactivated."),
	LOGIN_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "Login temporarily locked",
			"Too many failed logins for this username and client; try again later."),
	MALFORMED_REQUEST_BODY(HttpStatus.BAD_REQUEST, "Malformed request body",
			"The request body could not be read as JSON."),
	FORBIDDEN(HttpStatus.FORBIDDEN, "Forbidden",
			"The staff account does not hold the permission required for this action."),
	INVALID_SITE_REQUEST(HttpStatus.BAD_REQUEST, "Invalid site request",
			"The siteCode or name is missing or exceeds its allowed length."),
	INVALID_SITE_TOGGLE(HttpStatus.BAD_REQUEST, "Invalid site toggle",
			"A site toggle needs an 'enabled' boolean."),
	SITE_CODE_CONFLICT(HttpStatus.CONFLICT, "Site code already exists",
			"A site with this siteCode already exists."),
	INVALID_SITE_CONFIG(HttpStatus.BAD_REQUEST, "Invalid site configuration",
			"A site configuration value breaks the rules of its key."),
	UNKNOWN_CONFIG_KEY(HttpStatus.BAD_REQUEST, "Unknown site configuration key",
			"The requested key is not one of the twelve site configuration keys."),
	CONFIG_VERSION_CONFLICT(HttpStatus.CONFLICT, "Site configuration was changed",
			"Someone else changed this configuration item; carry the current version."),
	// 站点不存在与站点已停用共用这一个码与同一段文案，公开接口因此不泄露停用事实。
	SITE_NOT_FOUND(HttpStatus.NOT_FOUND, "Site not found",
			"The requested site is not available."),
	INVALID_ROLE_PERMISSIONS(HttpStatus.BAD_REQUEST, "Invalid role permission mapping",
			"The permission list contains a code that cannot be granted to a site role."),
	ROLE_NOT_FOUND(HttpStatus.NOT_FOUND, "Role not found",
			"The role is not one of the three built-in site roles."),
	INVALID_STAFF_ACCOUNT(HttpStatus.BAD_REQUEST, "Invalid staff account",
			"A staff account field breaks its rules."),
	STAFF_USERNAME_CONFLICT(HttpStatus.CONFLICT, "Username already exists",
			"Staff login usernames are globally unique."),
	STAFF_ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "Staff account not found",
			"The requested staff account does not exist."),
	STAFF_ACCOUNT_VERSION_CONFLICT(HttpStatus.CONFLICT, "Staff account was changed",
			"Someone else changed this staff account; carry the current version."),
	INVALID_SITE_MEMBERSHIP(HttpStatus.BAD_REQUEST, "Invalid site membership",
			"The role is not one of EDITOR, AUDITOR or ADMIN."),
	MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "Site member not found",
			"The staff account is not a member of this site."),
	INVALID_AUDIT_QUERY(HttpStatus.BAD_REQUEST, "Invalid audit query",
			"The audit log paging parameters are out of range."),
	INVALID_COLUMN_REQUEST(HttpStatus.BAD_REQUEST, "Invalid column request",
			"A column field breaks its rules."),
	COLUMN_TREE_TOO_DEEP(HttpStatus.BAD_REQUEST, "Column tree is too deep",
			"A column tree nests at most two levels."),
	COLUMN_CODE_CONFLICT(HttpStatus.CONFLICT, "Column code already exists",
			"Column codes are unique within a site."),
	COLUMN_NOT_FOUND(HttpStatus.NOT_FOUND, "Column not found",
			"The requested column does not exist in this site."),
	COLUMN_VERSION_CONFLICT(HttpStatus.CONFLICT, "Column was changed",
			"Someone else changed this column; carry the current version."),
	COLUMN_HAS_CHILDREN(HttpStatus.CONFLICT, "Column still has sub-columns",
			"Delete the sub-columns first, or deactivate this column instead."),
	INVALID_TAG_REQUEST(HttpStatus.BAD_REQUEST, "Invalid tag request",
			"A tag field or request parameter breaks its rules."),
	TAG_NOT_FOUND(HttpStatus.NOT_FOUND, "Tag not found",
			"The requested tag does not exist in this site."),
	TAG_NAME_CONFLICT(HttpStatus.CONFLICT, "Tag name already exists",
			"A tag with this normalized name already exists in this site."),
	TAG_VERSION_CONFLICT(HttpStatus.CONFLICT, "Tag was changed",
			"Someone else changed this tag; carry the current version."),
	TAG_HAS_REFERENCES(HttpStatus.CONFLICT, "Tag still has references",
			"A referenced tag can only be deactivated, not deleted."),
	TAG_DEACTIVATED(HttpStatus.CONFLICT, "Tag is deactivated",
			"A deactivated tag cannot be selected for new references."),
	INVALID_MEDIA_REQUEST(HttpStatus.BAD_REQUEST, "Invalid media request",
			"The upload or media query parameters break the rules."),
	MEDIA_TYPE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "Media type not allowed",
			"The file extension is not one of jpg/png/gif/mp3/wav/mp4."),
	MEDIA_DECODE_FAILED(HttpStatus.BAD_REQUEST, "Image could not be decoded",
			"The image cannot be decoded; no files were kept."),
	MEDIA_THUMBNAIL_FAILED(HttpStatus.BAD_REQUEST, "Thumbnail generation failed",
			"The thumbnail could not be generated; the whole upload was rejected."),
	MEDIA_SIGNATURE_MISMATCH(HttpStatus.BAD_REQUEST, "Media header signature mismatch",
			"The audio/video content does not match its claimed file type."),
	MEDIA_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "Media too large",
			"The upload exceeds the per-type size limit; it was aborted mid-stream."),
	MEDIA_STORAGE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Media storage error",
			"The media file could not be stored."),
	MEDIA_NOT_FOUND(HttpStatus.NOT_FOUND, "Media not found",
			"The requested media does not exist in this site."),
	MEDIA_HAS_REFERENCES(HttpStatus.CONFLICT, "Media is still referenced",
			"A media referenced by any revision or published version cannot be deleted."),
	INVALID_ARTICLE_REQUEST(HttpStatus.BAD_REQUEST, "Invalid article request",
			"An article field breaks its rules."),
	ARTICLE_NOT_FOUND(HttpStatus.NOT_FOUND, "Article not found",
			"The requested article does not exist in this site."),
	ARTICLE_SLUG_CONFLICT(HttpStatus.CONFLICT, "Article slug already exists",
			"Article slugs are unique within a site."),
	PUBLISHED_ARTICLE_SLUG_IMMUTABLE(HttpStatus.CONFLICT, "Published article slug is immutable",
			"A published article slug cannot be changed."),

	ARTICLE_VERSION_CONFLICT(HttpStatus.CONFLICT, "Article was changed",
			"Someone else changed this article; carry the current version."),
	ARTICLE_NOT_EDITABLE(HttpStatus.CONFLICT, "Article is not editable",
			"A revision under review or approved cannot be edited."),
	INVALID_ARTICLE_REVIEW_REQUEST(HttpStatus.BAD_REQUEST, "Invalid review request",
			"The decision must be APPROVE or REJECT."),
	SELF_REVIEW_FORBIDDEN(HttpStatus.FORBIDDEN, "Self review is forbidden",
			"A staff account cannot review content it submitted for review."),
	INVALID_REVIEW_QUEUE_QUERY(HttpStatus.BAD_REQUEST, "Invalid review queue query",
			"The status, sort field or paging parameter is not in the whitelist."),
	ARTICLE_SUBMISSION_REJECTED(HttpStatus.BAD_REQUEST, "Article is not ready for review",
			"Submission was rejected; every missing prerequisite is listed in 'problems'."),
	ARTICLE_REVIEW_STATE_CONFLICT(HttpStatus.CONFLICT, "Article review state conflict",
			"This content cannot move to that review state."),
	ARTICLE_TAG_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "Too many tags",
			"The article carries more tags than the site configuration allows."),
	SCHEDULED_PUBLICATION_OUT_OF_WINDOW(HttpStatus.BAD_REQUEST, "Scheduled publication time out of window",
			"The scheduled publication time falls outside the allowed window."),
	ARTICLE_SCHEDULE_CONFLICT(HttpStatus.CONFLICT, "No scheduled publication is pending",
			"This article has no pending scheduled publication that can be voided."),
	ARTICLE_PUBLICATION_STATE_CONFLICT(HttpStatus.CONFLICT, "Article publication state conflict",
			"This publication action is not allowed in the article's current publication state."),
	ARTICLE_DIFF_NOT_AVAILABLE(HttpStatus.CONFLICT, "Article diff not available",
			"The article has no active revision to compare with its published version."),
	ARTICLE_DELETE_REQUIRES_WITHDRAWAL(HttpStatus.CONFLICT, "Article must be withdrawn before deletion",
			"A published or approved article cannot be deleted; withdraw it first."),
	COLUMN_HAS_ARTICLES(HttpStatus.CONFLICT, "Column still has articles",
			"A column with articles can only be deactivated."),
	INVALID_PUBLIC_QUERY(HttpStatus.BAD_REQUEST, "Invalid public query",
			"The paging, sort or filter parameter is not in the whitelist."),
	INVALID_HOMEPAGE_LAYOUT(HttpStatus.BAD_REQUEST, "Invalid homepage layout",
			"A homepage module breaks the rules of its type."),
	HOMEPAGE_VERSION_CONFLICT(HttpStatus.CONFLICT, "Homepage layout was changed",
			"Someone else changed the homepage layout; carry the current version.");

	private final HttpStatus status;
	private final String title;
	private final String detail;

	ApiErrorCode(HttpStatus status, String title, String detail) {
		this.status = status;
		this.title = title;
		this.detail = detail;
	}

	public HttpStatus status() {
		return status;
	}

	public ProblemDetail problem() {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		problem.setProperty("code", name());
		return problem;
	}
}
