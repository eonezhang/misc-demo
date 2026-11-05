package cn.tripcrm.cms.server.application.error;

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
	MALFORMED_REQUEST_BODY(HttpStatus.BAD_REQUEST, "Malformed request body",
			"The request body could not be read as JSON.");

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
