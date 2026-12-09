package dev.microkernel.app;

import dev.microkernel.api.PublicEndpoint;
import dev.microkernel.api.RequiresPermission;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.MethodIntrospector;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.util.ClassUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class PluginRequestMappingHandlerMapping extends RequestMappingHandlerMapping {
	public static final String ROUTE_PREFIX = "/api/plugins";

	private static final Pattern PLUGIN_ID_PATTERN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,63}");

	public List<PluginRoute> registerPluginControllers(String pluginId,
			ConfigurableApplicationContext pluginContext, PluginRequestTracker requestTracker) {
		if (!PLUGIN_ID_PATTERN.matcher(pluginId).matches()) {
			throw new IllegalArgumentException("Plugin id is not a valid URL path segment: " + pluginId);
		}
		List<PluginRoute> mappings = new ArrayList<>();
		try {
			pluginContext.getBeansWithAnnotation(Controller.class).values().forEach(controller -> {
				requestTracker.register(pluginId, controller);
				Class<?> handlerType = ClassUtils.getUserClass(AopUtils.getTargetClass(controller));
				MethodIntrospector.MetadataLookup<RequestMappingInfo> metadataLookup =
						method -> getMappingForMethod(method, handlerType);
				Map<Method, RequestMappingInfo> handlerMethods =
						MethodIntrospector.selectMethods(handlerType, metadataLookup);
				RequestMappingInfo prefix = RequestMappingInfo.paths(ROUTE_PREFIX + "/" + pluginId)
						.options(getBuilderConfiguration()).build();
				handlerMethods.forEach((method, mapping) -> {
					boolean permissionProtected = AnnotatedElementUtils.findMergedAnnotation(method,
							RequiresPermission.class) != null;
					boolean publicEndpoint = AnnotatedElementUtils.findMergedAnnotation(method,
							PublicEndpoint.class) != null;
					if (permissionProtected == publicEndpoint) {
						throw new IllegalStateException("Plugin endpoint must declare exactly one access policy: "
								+ handlerType.getName() + "#" + method.getName());
					}
					RequestMappingInfo pluginMapping = prefix.combine(mapping);
					registerMapping(pluginMapping, controller, method);
					mappings.add(new PluginRoute(pluginMapping, controller, method));
				});
			});
		} catch (RuntimeException exception) {
			mappings.forEach(route -> unregisterMapping(route.mapping()));
			requestTracker.forget(pluginId);
			throw exception;
		}
		return List.copyOf(mappings);
	}

	public record PluginRoute(RequestMappingInfo mapping, Object controller, Method method) {
	}
}