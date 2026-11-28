package cn.tripcrm.cms.server.common.interfaces.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验字符串必须在给定白名单集合中。默认忽略空白与大小写；null 与空白交给 {@code @NotBlank} 处理。
 */
@Documented
@Constraint(validatedBy = OneOfValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface OneOf {

	String message() default "{validation.INVALID_OPTION}";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

	String[] values();

	boolean ignoreCase() default true;

	boolean allowBlank() default true;
}
