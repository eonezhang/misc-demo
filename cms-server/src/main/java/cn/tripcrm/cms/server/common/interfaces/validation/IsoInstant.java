package cn.tripcrm.cms.server.common.interfaces.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验字符串可解析为 ISO-8601 UTC 瞬时或带偏移时间；null 与空白由 {@code @NotBlank} 单独处理。
 */
@Documented
@Constraint(validatedBy = IsoInstantValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface IsoInstant {

	String message() default "{validation.INVALID_TIMESTAMP}";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

	boolean allowBlank() default true;

	/** 为 true 时要求必须显式携带偏移量（OffsetDateTime）。 */
	boolean requireOffset() default false;
}
