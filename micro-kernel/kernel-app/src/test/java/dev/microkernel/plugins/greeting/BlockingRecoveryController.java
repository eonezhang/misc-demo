package dev.microkernel.plugins.greeting;

import dev.microkernel.api.PublicEndpoint;
import dev.microkernel.app.PluginGreetingRecoveryHttpTest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BlockingRecoveryController {
	@GetMapping("/sample/block")
	@PublicEndpoint
	public String block() throws InterruptedException {
		PluginGreetingRecoveryHttpTest.requestStarted().countDown();
		PluginGreetingRecoveryHttpTest.releaseRequest().await();
		return "finished";
	}
}
