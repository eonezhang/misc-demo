package dev.microkernel.app;

import dev.microkernel.api.PublicEndpoint;
import dev.microkernel.core.PluginPermissionRegistry;
import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockAsyncContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

class PluginRequestTrackerAsyncTest {
	@Test
	void completesRequestOnceWhenCallableDispatchesAgain() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		AsyncController controller = new AsyncController(started, release);
		PluginRequestTracker tracker = new PluginRequestTracker(new PluginPermissionRegistry());
		tracker.register("async-test", controller);
		tracker.activate("async-test");
		MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).addInterceptors(tracker).build();
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			MvcResult initial = mvc.perform(get("/async")).andExpect(request().asyncStarted()).andReturn();
			assertTrue(started.await(2, TimeUnit.SECONDS));
			Future<?> stop = executor.submit(() -> tracker.drain("async-test", Duration.ofMillis(500)));
			assertFalse(stop.isDone());
			release.countDown();
			initial.getAsyncResult();
			mvc.perform(asyncDispatch(initial));
			assertDoesNotThrow(() -> stop.get(2, TimeUnit.SECONDS));
			assertDoesNotThrow(() -> tracker.drain("async-test", Duration.ZERO));
		} finally {
			release.countDown();
			executor.shutdownNow();
		}
	}

	@Test
	void duplicateAsyncCompletionCannotDrainReactivatedPlugin() throws Exception {
		AsyncController controller = new AsyncController(new CountDownLatch(1), new CountDownLatch(1));
		PluginRequestTracker tracker = new PluginRequestTracker(new PluginPermissionRegistry());
		HandlerMethod handler = new HandlerMethod(controller, AsyncController.class.getDeclaredMethod("async"));
		tracker.register("async-test", controller);
		tracker.activate("async-test");
		MockHttpServletRequest previous = new MockHttpServletRequest();
		previous.setAsyncSupported(true);
		assertTrue(tracker.preHandle(previous, new MockHttpServletResponse(), handler));
		previous.startAsync();
		tracker.afterConcurrentHandlingStarted(previous, new MockHttpServletResponse(), handler);
		AsyncListener previousCompletion = ((MockAsyncContext) previous.getAsyncContext()).getListeners().getFirst();

		previousCompletion.onComplete(new AsyncEvent(previous.getAsyncContext()));
		previous.setAsyncStarted(false);
		tracker.afterCompletion(previous, new MockHttpServletResponse(), handler, null);
		tracker.drain("async-test", Duration.ZERO);
		tracker.register("async-test", controller);
		tracker.activate("async-test");
		assertTrue(tracker.preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(), handler));

		previousCompletion.onComplete(new AsyncEvent(previous.getAsyncContext()));

		assertThrows(IllegalStateException.class, () -> tracker.drain("async-test", Duration.ZERO));
	}

	@RestController
	private static final class AsyncController {
		private final CountDownLatch started;
		private final CountDownLatch release;

		private AsyncController(CountDownLatch started, CountDownLatch release) {
			this.started = started;
			this.release = release;
		}

		@GetMapping("/async")
		@PublicEndpoint
		Callable<String> async() {
			return () -> {
				started.countDown();
				release.await();
				return "done";
			};
		}
	}
}
