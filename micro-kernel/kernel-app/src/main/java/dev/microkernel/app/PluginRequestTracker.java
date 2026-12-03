package dev.microkernel.app;

import dev.microkernel.api.PublicEndpoint;
import dev.microkernel.api.RequiresPermission;
import dev.microkernel.core.PluginPermissionRegistry;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

@Component
public final class PluginRequestTracker implements AsyncHandlerInterceptor {
	private static final String REQUEST_COMPLETION = PluginRequestTracker.class.getName() + ".completion";
	private final Map<Object, String> controllerOwners = new IdentityHashMap<>();
	private final Map<String, RequestState> requestStates = new java.util.HashMap<>();
	private final PluginPermissionRegistry permissionRegistry;

	public PluginRequestTracker(PluginPermissionRegistry permissionRegistry) {
		this.permissionRegistry = permissionRegistry;
	}

	synchronized void register(String pluginId, Object controller) {
		controllerOwners.put(controller, pluginId);
		requestStates.computeIfAbsent(pluginId, ignored -> new RequestState()).draining = true;
	}

	synchronized void activate(String pluginId) {
		requestStates.computeIfAbsent(pluginId, ignored -> new RequestState()).draining = false;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if (!(handler instanceof HandlerMethod handlerMethod)) {
			return true;
		}
		if (request.getAttribute(REQUEST_COMPLETION) != null) {
			return true;
		}
		String permissionDenied = authorizationFailure(handlerMethod);
		if (permissionDenied != null) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			return false;
		}
		String pluginId;
		RequestState state;
		synchronized (this) {
			pluginId = controllerOwners.get(handlerMethod.getBean());
			if (pluginId == null) {
				return true;
			}
			state = requestStates.get(pluginId);
			if (state == null || state.draining) {
				response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
				response.setHeader("Retry-After", "1");
				return false;
			}
			state.activeRequests++;
		}
		request.setAttribute(REQUEST_COMPLETION, new RequestCompletion(state));
		return true;
	}

	private void registerAsyncCompletion(HttpServletRequest request) {
		request.getAsyncContext().addListener(new AsyncListener() {
			@Override
			public void onComplete(AsyncEvent event) {
				completeRequest(request);
			}

			@Override
			public void onTimeout(AsyncEvent event) {
			}

			@Override
			public void onError(AsyncEvent event) {
			}

			@Override
			public void onStartAsync(AsyncEvent event) {
			}
		});
	}

	private String authorizationFailure(HandlerMethod handlerMethod) {
		String pluginId = ownerOf(handlerMethod.getBean());
		if (pluginId == null) {
			return null;
		}
		PublicEndpoint publicEndpoint = AnnotatedElementUtils.findMergedAnnotation(
				handlerMethod.getMethod(), PublicEndpoint.class);
		if (publicEndpoint != null) {
			return null;
		}
		RequiresPermission requiredPermission = AnnotatedElementUtils.findMergedAnnotation(
				handlerMethod.getMethod(), RequiresPermission.class);
		if (requiredPermission == null) {
			return "Missing endpoint access policy";
		}
		if (!permissionRegistry.isDeclared(pluginId, requiredPermission.value())) {
			return "Undeclared endpoint permission";
		}
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			return "Unauthenticated";
		}
		String requiredAuthority = PluginPermissionRegistry.authority(pluginId, requiredPermission.value());
		Set<String> authorities = authentication.getAuthorities().stream()
				.map(authority -> authority.getAuthority())
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
		return authorities.contains(requiredAuthority) ? null : "Permission denied";
	}

	private synchronized String ownerOf(Object controller) {
		return controllerOwners.get(controller);
	}

	@Override
	public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if (request.getAttribute(REQUEST_COMPLETION) instanceof RequestCompletion) {
			registerAsyncCompletion(request);
		}
	}

	@Override
	public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
			Exception exception) {
		if (request.isAsyncStarted()) {
			return;
		}
		completeRequest(request);
	}

	private void completeRequest(HttpServletRequest request) {
		if (!(request.getAttribute(REQUEST_COMPLETION) instanceof RequestCompletion completion)) {
			return;
		}
		request.removeAttribute(REQUEST_COMPLETION);
		synchronized (this) {
			if (--completion.state.activeRequests == 0) {
				notifyAll();
			}
		}
	}

	synchronized void beginDrain(String pluginId) {
		requestStates.computeIfAbsent(pluginId, ignored -> new RequestState()).draining = true;
	}

	synchronized void drain(String pluginId, Duration timeout) {
		RequestState state = requestStates.computeIfAbsent(pluginId, ignored -> new RequestState());
		state.draining = true;
		long deadline = System.nanoTime() + timeout.toNanos();
		while (state.activeRequests > 0) {
			long remaining = deadline - System.nanoTime();
			if (remaining <= 0) {
				throw new IllegalStateException("Timed out waiting for requests to drain for plugin " + pluginId);
			}
			try {
				long millis = Math.max(1, java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(remaining));
				wait(millis);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException("Interrupted while draining plugin " + pluginId, exception);
			}
		}
		controllerOwners.entrySet().removeIf(entry -> entry.getValue().equals(pluginId));
		requestStates.remove(pluginId);
	}

	synchronized void forget(String pluginId) {
		controllerOwners.entrySet().removeIf(entry -> entry.getValue().equals(pluginId));
		requestStates.remove(pluginId);
	}

	private static final class RequestCompletion {
		private final RequestState state;

		private RequestCompletion(RequestState state) {
			this.state = state;
		}
	}

	private static final class RequestState {
		private int activeRequests;
		private boolean draining;
	}
}