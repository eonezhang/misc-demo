package cn.tripcrm.cms.server.article.interfaces.validation;

import cn.tripcrm.cms.server.article.interfaces.dto.ReviewDecisionRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Locale;

public class ValidReviewDecisionValidator
		implements ConstraintValidator<ValidReviewDecision, ReviewDecisionRequest> {

	@Override
	public boolean isValid(ReviewDecisionRequest request, ConstraintValidatorContext context) {
		if (request == null || request.decision() == null || request.decision().isBlank()) {
			return true;
		}
		String decision = request.decision().strip().toUpperCase(Locale.ROOT);
		if (!"REJECT".equals(decision)) {
			return true;
		}
		boolean valid = true;
		if (request.publishAt() != null && !request.publishAt().isBlank()) {
			addViolation(context, "publishAt", "{validation.PUBLISH_AT_NOT_ALLOWED}");
			valid = false;
		}
		if (request.reason() == null || request.reason().isBlank()) {
			addViolation(context, "reason", "{validation.REASON_REQUIRED}");
			valid = false;
		}
		return valid;
	}

	private static void addViolation(ConstraintValidatorContext context, String property, String template) {
		context.disableDefaultConstraintViolation();
		context.buildConstraintViolationWithTemplate(template)
				.addPropertyNode(property)
				.addConstraintViolation();
	}
}
