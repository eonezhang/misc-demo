package dev.microkernel.app;

import dev.microkernel.api.PublicEndpoint;
import dev.microkernel.core.PluginPermissionRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.handler.MappedInterceptor;
import org.springframework.web.util.ServletRequestPathUtils;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginMvcConfigurationTest {
	@Test
	void trackerInterceptorOnlyAppliesToPluginRoutes() throws Exception {
		PluginRequestTracker tracker = new PluginRequestTracker(new PluginPermissionRegistry());
		InterceptorRegistry registry = new InterceptorRegistry();
		new PluginMvcConfiguration(tracker).addInterceptors(registry);

		MappedInterceptor interceptor = assertInstanceOf(MappedInterceptor.class, firstRegisteredInterceptor(registry));

		assertTrue(matches(interceptor, "/api/plugins/demo/sample/hello"));
		assertFalse(matches(interceptor, "/api/greetings"));
		assertFalse(matches(interceptor, "/actuator/health"));
		assertFalse(matches(interceptor, "/"));
	}

	private static boolean matches(MappedInterceptor interceptor, String path) {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
		// MappedInterceptor reads the cached lookup path, exactly as DispatcherServlet does.
		ServletRequestPathUtils.parseAndCache(request);
		return interceptor.matches(request);
	}

	/** Reads the registry's protected state so the assertion targets what MVC would actually apply. */
	private static Object firstRegisteredInterceptor(InterceptorRegistry registry) throws Exception {
		Method registrations = InterceptorRegistry.class.getDeclaredMethod("getInterceptors");
		registrations.setAccessible(true);
		return ((List<?>) registrations.invoke(registry)).getFirst();
	}

	@Test
	void ownershipStaysIdentityBasedAcrossMapUpdates() throws Exception {
		PluginRequestTracker tracker = new PluginRequestTracker(new PluginPermissionRegistry());
		EqualController owned = new EqualController();
		EqualController lookalike = new EqualController();
		// The two handlers compare equal, so only identity can keep them apart.
		assertTrue(owned.equals(lookalike));

		tracker.register("identity-test", owned);
		tracker.activate("identity-test");

		HandlerMethod ownedHandler = new HandlerMethod(owned, EqualController.class.getDeclaredMethod("ping"));
		HandlerMethod lookalikeHandler = new HandlerMethod(lookalike, EqualController.class.getDeclaredMethod("ping"));

		MockHttpServletRequest ownedRequest = new MockHttpServletRequest();
		assertTrue(tracker.preHandle(ownedRequest, new MockHttpServletResponse(), ownedHandler));
		assertNotNull(ownedRequest.getAttribute(PluginRequestTracker.class.getName() + ".completion"));

		MockHttpServletRequest lookalikeRequest = new MockHttpServletRequest();
		assertTrue(tracker.preHandle(lookalikeRequest, new MockHttpServletResponse(), lookalikeHandler));
		assertNull(lookalikeRequest.getAttribute(PluginRequestTracker.class.getName() + ".completion"));

		tracker.afterCompletion(ownedRequest, new MockHttpServletResponse(), ownedHandler, null);
		tracker.drain("identity-test", Duration.ofSeconds(1));
	}

	@RestController
	private static final class EqualController {
		@GetMapping("/ping")
		@PublicEndpoint
		String ping() {
			return "pong";
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof EqualController;
		}

		@Override
		public int hashCode() {
			return EqualController.class.hashCode();
		}
	}
}