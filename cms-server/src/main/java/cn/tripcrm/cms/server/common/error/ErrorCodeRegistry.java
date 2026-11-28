package cn.tripcrm.cms.server.common.error;

import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 扫描并校验全应用内所有 {@link ErrorCode} 枚举：启动时保证错误码全局唯一，
 * 并供 {@code @InvalidRequestCode} 与目录测试检索。
 */
@Component
public class ErrorCodeRegistry {

	private static final String BASE_PACKAGE = "cn.tripcrm.cms.server";

	private final Map<String, ErrorCode> byCode;

	public ErrorCodeRegistry() {
		this.byCode = scanErrorCodes(BASE_PACKAGE);
	}

	public Optional<ErrorCode> find(String code) {
		return Optional.ofNullable(byCode.get(code));
	}

	public ErrorCode require(String code) {
		ErrorCode found = byCode.get(code);
		if (found == null) {
			throw new IllegalStateException("Unregistered ErrorCode: " + code);
		}
		return found;
	}

	public Collection<ErrorCode> all() {
		return byCode.values();
	}

	private static Map<String, ErrorCode> scanErrorCodes(String basePackage) {
		ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
			@Override
			protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
				return beanDefinition.getMetadata().isIndependent();
			}
		};
		scanner.addIncludeFilter(new AssignableTypeFilter(ErrorCode.class));

		Map<String, ErrorCode> map = new LinkedHashMap<>();
		for (var candidate : scanner.findCandidateComponents(basePackage)) {
			Class<?> type = ClassUtils.resolveClassName(candidate.getBeanClassName(),
					ErrorCodeRegistry.class.getClassLoader());
			if (!type.isEnum()) {
				continue;
			}
			for (Object constant : type.getEnumConstants()) {
				ErrorCode errorCode = (ErrorCode) constant;
				ErrorCode previous = map.putIfAbsent(errorCode.code(), errorCode);
				if (previous != null) {
					throw new IllegalStateException("Duplicate ErrorCode '" + errorCode.code() + "' in "
							+ previous.getClass().getName() + " and " + type.getName());
				}
			}
		}
		return Collections.unmodifiableMap(map);
	}
}
