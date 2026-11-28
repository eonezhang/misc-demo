package cn.tripcrm.cms.server.homepage.interfaces.validation;

import cn.tripcrm.cms.server.homepage.domain.HomepageModule;
import cn.tripcrm.cms.server.homepage.interfaces.dto.UpdateHomepageLayoutRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ValidHomepageModuleValidator
		implements ConstraintValidator<ValidHomepageModule, UpdateHomepageLayoutRequest.ModuleRequest> {

	@Override
	public boolean isValid(UpdateHomepageLayoutRequest.ModuleRequest module,
			ConstraintValidatorContext context) {
		if (module == null || module.type() == null || module.type().isBlank()) {
			return true;
		}
		String type = module.type().strip().toUpperCase(Locale.ROOT);
		return switch (type) {
			case "LATEST" -> validateSizeRequired(module.size(), context);
			case "COLUMN" -> validateColumn(module, context);
			case "FEATURED" -> validateFeatured(module.articles(), context);
			default -> true;
		};
	}

	private static boolean validateSizeRequired(Integer size, ConstraintValidatorContext context) {
		if (size == null) {
			addViolation(context, "size", "{validation.SIZE_REQUIRED}");
			return false;
		}
		return true;
	}

	private static boolean validateColumn(UpdateHomepageLayoutRequest.ModuleRequest module,
			ConstraintValidatorContext context) {
		boolean valid = true;
		if (module.size() == null) {
			addViolation(context, "size", "{validation.SIZE_REQUIRED}");
			valid = false;
		}
		if (module.columnCode() == null || module.columnCode().isBlank()) {
			addViolation(context, "columnCode", "{validation.COLUMN_REQUIRED}");
			valid = false;
		}
		return valid;
	}

	private static boolean validateFeatured(List<UpdateHomepageLayoutRequest.ArticleRequest> articles,
			ConstraintValidatorContext context) {
		if (articles == null) {
			addViolation(context, "articles", "{validation.ARTICLES_REQUIRED}");
			return false;
		}
		if (articles.size() < HomepageModule.MIN_SIZE || articles.size() > HomepageModule.MAX_SIZE) {
			addViolation(context, "articles", "{validation.FEATURED_SIZE_OUT_OF_RANGE}");
			return false;
		}
		Set<Long> seen = new HashSet<>();
		int banners = 0;
		for (UpdateHomepageLayoutRequest.ArticleRequest item : articles) {
			if (item != null && item.articleId() != null && !seen.add(item.articleId())) {
				addViolation(context, "articles", "{validation.FEATURED_ARTICLE_DUPLICATED}");
				return false;
			}
			if (item != null && Boolean.TRUE.equals(item.banner())) {
				banners++;
			}
		}
		if (banners > 1) {
			addViolation(context, "articles", "{validation.FEATURED_MULTIPLE_BANNERS}");
			return false;
		}
		return true;
	}

	private static void addViolation(ConstraintValidatorContext context, String property, String template) {
		context.disableDefaultConstraintViolation();
		context.buildConstraintViolationWithTemplate(template)
				.addPropertyNode(property)
				.addConstraintViolation();
	}
}
