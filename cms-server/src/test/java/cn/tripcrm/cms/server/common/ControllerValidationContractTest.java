package cn.tripcrm.cms.server.common;

import cn.tripcrm.cms.server.staff.interfaces.AdminLoginController;
import jakarta.validation.Constraint;
import jakarta.validation.Valid;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 守护所有控制器与请求 DTO 的校验契约：
 * 1. 除刻意回 401 BAD_CREDENTIALS 的登录入口外，所有 {@code @RequestBody} 必须启用 {@code @Valid}；
 * 2. 所有显式声明 {@code {validation.*}} 模板的约束注解在中英文消息资源中都有定义。
 */
class ControllerValidationContractTest {

	private static final Pattern VALIDATION_KEY = Pattern.compile("^\\{(validation\\.[A-Z0-9_]+)}$");

	@Test
	void everyControllerRequestBodyIsValidatedExceptLogin() {
		ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
		scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

		for (var candidate : scanner.findCandidateComponents("cn.tripcrm.cms.server")) {
			Class<?> controller = ClassUtils.resolveClassName(candidate.getBeanClassName(),
					ControllerValidationContractTest.class.getClassLoader());
			for (Method method : controller.getDeclaredMethods()) {
				for (Parameter param : method.getParameters()) {
					if (!param.isAnnotationPresent(RequestBody.class)) {
						continue;
					}
					if (controller == AdminLoginController.class && "login".equals(method.getName())) {
						continue;
					}
					assertThat(param.isAnnotationPresent(Valid.class))
							.as("%s#%s parameter %s with @RequestBody must carry @Valid",
									controller.getSimpleName(), method.getName(), param.getName())
							.isTrue();
				}
			}
		}
	}

	@Test
	void everyDeclaredValidationMessageKeyExistsInChineseAndEnglishBundles() throws IOException {
		Properties zh = loadProperties("messages.properties");
		Properties en = loadProperties("messages_en.properties");

		ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
			@Override
			protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
				return true;
			}
		};
		scanner.addIncludeFilter((metadataReader, _) ->
				metadataReader.getClassMetadata().getClassName().startsWith("cn.tripcrm.cms.server."));

		for (var candidate : scanner.findCandidateComponents("cn.tripcrm.cms.server")) {
			Class<?> type = ClassUtils.resolveClassName(candidate.getBeanClassName(),
					ControllerValidationContractTest.class.getClassLoader());
			checkAnnotations(type.getAnnotations(), type.getSimpleName(), zh, en);
			for (RecordComponent component : type.getRecordComponents() != null
					? type.getRecordComponents() : new RecordComponent[0]) {
				checkAnnotations(component.getAnnotations(),
						type.getSimpleName() + "." + component.getName(), zh, en);
			}
			for (Method method : type.getDeclaredMethods()) {
				for (Parameter param : method.getParameters()) {
					checkAnnotations(param.getAnnotations(),
							type.getSimpleName() + "#" + method.getName() + "(" + param.getName() + ")", zh, en);
				}
			}
		}
	}

	private static void checkAnnotations(Annotation[] annotations, String location, Properties zh, Properties en) {
		for (Annotation annotation : annotations) {
			if (!annotation.annotationType().isAnnotationPresent(Constraint.class)) {
				continue;
			}
			try {
				Method messageMethod = annotation.annotationType().getMethod("message");
				String template = (String) messageMethod.invoke(annotation);
				Matcher matcher = VALIDATION_KEY.matcher(template);
				if (matcher.matches()) {
					String key = matcher.group(1);
					assertThat(zh.getProperty(key)).as("zh %s at %s", key, location).isNotBlank();
					assertThat(en.getProperty(key)).as("en %s at %s", key, location).isNotBlank();
				}
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	private static Properties loadProperties(String resourcePath) throws IOException {
		Properties properties = new Properties();
		try (var reader = new InputStreamReader(new ClassPathResource(resourcePath).getInputStream(),
				StandardCharsets.UTF_8)) {
			properties.load(reader);
		}
		return properties;
	}
}
