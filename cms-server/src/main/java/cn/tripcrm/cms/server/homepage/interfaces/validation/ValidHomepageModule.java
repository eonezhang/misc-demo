package cn.tripcrm.cms.server.homepage.interfaces.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 按模块类型校验首页模块请求对象的跨字段必填与精选规则。 */
@Documented
@Constraint(validatedBy = ValidHomepageModuleValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidHomepageModule {

	String message() default "{validation.INVALID_VALUE}";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
