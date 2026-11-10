package cn.tripcrm.cms.server.interfaces.rest.media;

import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.media.MediaAccessDeniedException;
import cn.tripcrm.cms.server.domain.media.MediaHasReferencesException;
import cn.tripcrm.cms.server.domain.media.MediaNotFoundException;
import cn.tripcrm.cms.server.domain.media.MediaRejectedException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.Map;

/** 媒体的错误体：领域 Reason 翻成机器可读 code；容器侧 multipart 异常也收进同一形状。 */
@RestControllerAdvice
public class MediaProblemAdvice {

	@ExceptionHandler(MediaRejectedException.class)
	public ResponseEntity<ProblemDetail> rejected(MediaRejectedException rejected) {
		return switch (rejected.reason()) {
			case INVALID_FILENAME, EMPTY -> fieldProblem("file", rejected.reason().name());
			case UNSUPPORTED_TYPE -> typeProblem(rejected, "EXTENSION_NOT_ALLOWED");
			case WEBP_NOT_ALLOWED -> typeProblem(rejected, "WEBP_NOT_DECODABLE");
			case DECODE_FAILED -> ProblemResponses.of(ApiErrorCode.MEDIA_DECODE_FAILED);
			case THUMBNAIL_FAILED -> ProblemResponses.of(ApiErrorCode.MEDIA_THUMBNAIL_FAILED);
			case SIGNATURE_MISMATCH -> ProblemResponses.of(ApiErrorCode.MEDIA_SIGNATURE_MISMATCH);
			case TOO_LARGE -> ProblemResponses.of(ApiErrorCode.MEDIA_TOO_LARGE);
			case STORAGE_ERROR -> ProblemResponses.of(ApiErrorCode.MEDIA_STORAGE_ERROR);
		};
	}

	@ExceptionHandler(InvalidMediaQueryException.class)
	public ResponseEntity<ProblemDetail> invalidQuery(InvalidMediaQueryException invalid) {
		return fieldProblem(invalid.field(), invalid.code());
	}

	@ExceptionHandler(MediaAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> accessDenied() {
		return ProblemResponses.of(ApiErrorCode.FORBIDDEN);
	}

	/** 媒体不存在、已被删除/停用，或属于别的站点：统一 404。 */
	@ExceptionHandler(MediaNotFoundException.class)
	public ResponseEntity<ProblemDetail> mediaNotFound() {
		return ProblemResponses.of(ApiErrorCode.MEDIA_NOT_FOUND);
	}

	/** 仍被 Revision 或 PublishedVersion 引用：409，绝不删出坏图。 */
	@ExceptionHandler(MediaHasReferencesException.class)
	public ResponseEntity<ProblemDetail> mediaHasReferences() {
		return ProblemResponses.of(ApiErrorCode.MEDIA_HAS_REFERENCES);
	}

	/** 容器在 multipart 上限处直接拒的巨型上传：与应用内 TOO_LARGE 同码。 */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ProblemDetail> containerTooLarge() {
		return ProblemResponses.of(ApiErrorCode.MEDIA_TOO_LARGE);
	}

	/** 缺失 file 部件或 multipart 解析失败：统一 400，不回显请求内容。 */
	@ExceptionHandler({MultipartException.class, MissingServletRequestPartException.class})
	public ResponseEntity<ProblemDetail> malformedMultipart() {
		return fieldProblem("file", "FILE_REQUIRED");
	}

	private ResponseEntity<ProblemDetail> typeProblem(MediaRejectedException rejected, String reason) {
		ProblemDetail problem = ApiErrorCode.MEDIA_TYPE_NOT_ALLOWED.problem();
		problem.setProperty("reason", reason);
		if (rejected.detail() != null) {
			problem.setProperty("extension", rejected.detail());
		}
		return ProblemResponses.of(problem);
	}

	private ResponseEntity<ProblemDetail> fieldProblem(String field, String code) {
		ProblemDetail problem = ApiErrorCode.INVALID_MEDIA_REQUEST.problem();
		problem.setProperty("errors", Map.of(field, code));
		return ProblemResponses.of(problem);
	}
}
