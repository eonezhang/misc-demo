package cn.tripcrm.cms.server.article.interfaces.validation;

import cn.tripcrm.cms.server.article.domain.value.SeoMetadata;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;

public class ValidSeoKeywordsValidator implements ConstraintValidator<ValidSeoKeywords, List<String>> {

	@Override
	public boolean isValid(List<String> keywords, ConstraintValidatorContext context) {
		if (keywords == null) {
			return true;
		}
		if (keywords.size() > SeoMetadata.MAX_KEYWORDS) {
			return reject(context, "{validation.TOO_MANY_KEYWORDS}");
		}
		for (String keyword : keywords) {
			if (keyword == null || keyword.isBlank()) {
				return reject(context, "{validation.KEYWORD_REQUIRED}");
			}
			if (keyword.strip().length() > SeoMetadata.MAX_KEYWORD_LENGTH) {
				return reject(context, "{validation.KEYWORD_TOO_LONG}");
			}
		}
		return true;
	}

	private static boolean reject(ConstraintValidatorContext context, String template) {
		context.disableDefaultConstraintViolation();
		context.buildConstraintViolationWithTemplate(template).addConstraintViolation();
		return false;
	}
}
