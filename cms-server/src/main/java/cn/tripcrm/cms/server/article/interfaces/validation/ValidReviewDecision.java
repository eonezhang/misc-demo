package cn.tripcrm.cms.server.article.interfaces.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 校验审核裁决的跨字段约束（打回时必须提供理由且不能携带预约发布时间）。 */
@Documented
@Constraint(validatedBy = ValidReviewDecisionValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidReviewDecision {

	String message() default "{validation.INVALID_VALUE}";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
