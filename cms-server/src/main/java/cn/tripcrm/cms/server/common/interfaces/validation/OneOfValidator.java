package cn.tripcrm.cms.server.common.interfaces.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public class OneOfValidator implements ConstraintValidator<OneOf, String> {

	private Set<String> allowed;
	private boolean ignoreCase;
	private boolean allowBlank;

	@Override
	public void initialize(OneOf annotation) {
		this.ignoreCase = annotation.ignoreCase();
		this.allowBlank = annotation.allowBlank();
		this.allowed = Arrays.stream(annotation.values())
				.map(value -> ignoreCase ? value.toUpperCase(Locale.ROOT) : value)
				.collect(Collectors.toUnmodifiableSet());
	}

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null || value.isBlank()) {
			return allowBlank;
		}
		String stripped = value.strip();
		String candidate = ignoreCase ? stripped.toUpperCase(Locale.ROOT) : stripped;
		return allowed.contains(candidate);
	}
}
