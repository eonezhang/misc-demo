package dev.microkernel.app;

import dev.microkernel.api.PublicEndpoint;
import dev.microkernel.core.PluginPermissionRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PluginRestContributionHandlerTest {
	@Test
	void restoresRouteWhenRequestDrainTimesOut() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		BlockingController controller = new BlockingController(started, release);
		PluginRequestTracker tracker = new PluginRequestTracker(new PluginPermissionRegistry());
		PluginRequestMappingHandlerMapping mapping = new PluginRequestMappingHandlerMapping();
		try (AnnotationConfigApplicationContext pluginContext = new AnnotationConfigApplicationContext()) {
			pluginContext.registerBean(BlockingController.class, () -> controller);
			pluginContext.refresh();
			PluginRestContributionHandler handler = new PluginRestContributionHandler(mapping, tracker,
					Duration.ofMillis(50));
			var contribution = handler.apply("blocking-rest", pluginContext);
			contribution.activate();
			MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).addInterceptors(tracker).build();
			ExecutorService executor = Executors.newSingleThreadExecutor();
			try {
				Future<?> request = executor.submit(() -> mvc.perform(get("/blocking")));
				assertTrue(started.await(2, TimeUnit.SECONDS));
				assertThrows(IllegalStateException.class, contribution::revoke);

				contribution.restore();
				mvc.perform(get("/health"))
						.andExpect(status().isOk())
						.andExpect(content().string("healthy"));

				release.countDown();
				request.get(2, TimeUnit.SECONDS);
				contribution.revoke();
				contribution.completeRevoke();
			} finally {
				release.countDown();
				executor.shutdownNow();
			}
		}
	}

	@RestController
	private static final class BlockingController {
		private final CountDownLatch started;
		private final CountDownLatch release;

		private BlockingController(CountDownLatch started, CountDownLatch release) {
			this.started = started;
			this.release = release;
		}

		@GetMapping("/blocking")
		@PublicEndpoint
		String blocking() throws InterruptedException {
			started.countDown();
			release.await();
			return "finished";
		}

		@GetMapping("/health")
		@PublicEndpoint
		String health() {
			return "healthy";
		}
	}
}
