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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public final class PluginRequestTracker implements AsyncHandlerInterceptor {
	private static final String REQUEST_COMPLETION = PluginRequestTracker.class.getName() + ".completion";
	// Replaced wholesale on register/forget, so hot-path lookups need no lock while keeping
	// identity (==) semantics for controllers that override equals/hashCode.
	private volatile Map<Object, String> controllerOwners = Map.of();
	private final ConcurrentMap<String, RequestState> requestStates = new ConcurrentHashMap<>();
	private final PluginPermissionRegistry permissionRegistry;

	public PluginRequestTracker(PluginPermissionRegistry permissionRegistry) {
		this.permissionRegistry = permissionRegistry;
	}

	void register(String pluginId, Object controller) {
		synchronized (this) {
			IdentityHashMap<Object, String> owners = new IdentityHashMap<>(controllerOwners);
			owners.put(controller, pluginId);
			controllerOwners = owners;
		}
		stateFor(pluginId).beginDraining();
	}

	void activate(String pluginId) {
		stateFor(pluginId).resume();
	}

	private RequestState stateFor(String pluginId) {
		return requestStates.computeIfAbsent(pluginId, ignored -> new RequestState());
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if (!(handler instanceof HandlerMethod handlerMethod)) {
			return true;
		}
		if (request.getAttribute(REQUEST_COMPLETION) != null) {
			return true;
		}
		String pluginId = controllerOwners.get(handlerMethod.getBean());
		if (pluginId == null) {
			return true;
		}
		String permissionDenied = authorizationFailure(handlerMethod, pluginId);
		if (permissionDenied != null) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			return false;
		}
		RequestState state = requestStates.get(pluginId);
		if (state == null) {
			return true;
		}
		if (!state.tryAcquire()) {
			response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
			response.setHeader("Retry-After", "1");
			return false;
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

	private String authorizationFailure(HandlerMethod handlerMethod, String pluginId) {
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
		completion.state.release();
	}

	void beginDrain(String pluginId) {
		stateFor(pluginId).beginDraining();
	}

	void awaitDrained(String pluginId, Duration timeout) {
		RequestState state = stateFor(pluginId);
		state.beginDraining();
		state.awaitZero(pluginId, timeout);
	}

	void finishDrain(String pluginId) {
		RequestState state = requestStates.get(pluginId);
		if (state == null || !state.drained()) {
			throw new IllegalStateException("Plugin requests have not drained: " + pluginId);
		}
		forget(pluginId);
	}

	void drain(String pluginId, Duration timeout) {
		beginDrain(pluginId);
		awaitDrained(pluginId, timeout);
		finishDrain(pluginId);
	}

	void forget(String pluginId) {
		synchronized (this) {
			IdentityHashMap<Object, String> owners = new IdentityHashMap<>(controllerOwners);
			owners.entrySet().removeIf(entry -> entry.getValue().equals(pluginId));
			controllerOwners = owners;
		}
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

		private synchronized boolean tryAcquire() {
			if (draining) {
				return false;
			}
			activeRequests++;
			return true;
		}

		private synchronized void beginDraining() {
			draining = true;
		}

		private synchronized void resume() {
			draining = false;
		}

		private synchronized boolean drained() {
			return activeRequests == 0;
		}

		private synchronized void release() {
			if (--activeRequests == 0) {
				notifyAll();
			}
		}

		private synchronized void awaitZero(String pluginId, Duration timeout) {
			long deadline = System.nanoTime() + timeout.toNanos();
			while (activeRequests > 0) {
				long remaining = deadline - System.nanoTime();
				if (remaining <= 0) {
					throw new IllegalStateException("Timed out waiting for requests to drain for plugin " + pluginId);
				}
				try {
					wait(Math.max(1, java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(remaining)));
				} catch (InterruptedException exception) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException("Interrupted while draining plugin " + pluginId, exception);
				}
			}
		}
	}
}