package cn.tripcrm.cms.server.wechat.interfaces.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 跨字段规则：仅粉丝可留言必须以开启留言为前提，违规则绑定到 onlyFansCanComment 字段。 */
@Documented
@Constraint(validatedBy = ValidWechatCommentSettingsValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidWechatCommentSettings {

	String message() default "{validation.WECHAT_ONLY_FANS_REQUIRES_COMMENTS}";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
