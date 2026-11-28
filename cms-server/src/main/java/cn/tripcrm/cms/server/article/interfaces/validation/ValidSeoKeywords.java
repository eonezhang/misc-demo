package cn.tripcrm.cms.server.article.interfaces.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 校验 SEO 关键词列表数量及每个关键词的非空与长度上限。 */
@Documented
@Constraint(validatedBy = ValidSeoKeywordsValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSeoKeywords {

	String message() default "{validation.INVALID_VALUE}";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
