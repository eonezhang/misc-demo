package cn.tripcrm.cms.server.common.interfaces.validation;

import cn.tripcrm.cms.server.common.error.ErrorCodeRegistry;
import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.Method;

/**
 * 启动期自检：控制器类与方法上所有 {@link InvalidRequestCode} 声明的编码都必须已注册在
 * {@link ErrorCodeRegistry} 中，防止拼写错误在运行时落成兜底码。
 */
@Component
public class InvalidRequestCodeValidator implements SmartInitializingSingleton {

	private final RequestMappingHandlerMapping handlerMapping;
	private final ErrorCodeRegistry errorCodes;

	public InvalidRequestCodeValidator(
			@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping,
			ErrorCodeRegistry errorCodes) {
		this.handlerMapping = handlerMapping;
		this.errorCodes = errorCodes;
	}

	@Override
	public void afterSingletonsInstantiated() {
		for (HandlerMethod handler : handlerMapping.getHandlerMethods().values()) {
			Class<?> controllerType = handler.getBeanType();
			InvalidRequestCode classCode = AnnotationUtils.findAnnotation(controllerType, InvalidRequestCode.class);
			if (classCode != null) {
				errorCodes.require(classCode.value());
			}
			Method method = handler.getMethod();
			InvalidRequestCode methodCode = AnnotationUtils.findAnnotation(method, InvalidRequestCode.class);
			if (methodCode != null) {
				errorCodes.require(methodCode.value());
			}
		}
	}
}
