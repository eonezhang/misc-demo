package cn.tripcrm.cms.server.common.interfaces.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.OffsetDateTime;

public class IsoInstantValidator implements ConstraintValidator<IsoInstant, String> {

	private boolean allowBlank;
	private boolean requireOffset;

	@Override
	public void initialize(IsoInstant annotation) {
		this.allowBlank = annotation.allowBlank();
		this.requireOffset = annotation.requireOffset();
	}

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null || value.isBlank()) {
			return allowBlank;
		}
		String stripped = value.strip();
		try {
			if (requireOffset) {
				OffsetDateTime.parse(stripped);
			} else {
				Instant.parse(stripped);
			}
			return true;
		} catch (DateTimeException _) {
			return false;
		}
	}
}
