package cn.tripcrm.cms.server.wechat.interfaces.validation;

import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatAccountSettingsRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidWechatCommentSettingsValidator
		implements ConstraintValidator<ValidWechatCommentSettings, WechatAccountSettingsRequest> {

	@Override
	public boolean isValid(WechatAccountSettingsRequest request, ConstraintValidatorContext context) {
		if (request == null || !Boolean.TRUE.equals(request.onlyFansCanComment())
				|| Boolean.TRUE.equals(request.commentEnabled())) {
			return true;
		}
		context.disableDefaultConstraintViolation();
		context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
				.addPropertyNode("onlyFansCanComment")
				.addConstraintViolation();
		return false;
	}
}
