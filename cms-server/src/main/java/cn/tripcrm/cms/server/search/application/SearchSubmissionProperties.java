package cn.tripcrm.cms.server.search.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

@ConfigurationProperties(prefix = "cms.search-submission")
public record SearchSubmissionProperties(boolean pollingEnabled, long pollIntervalMs, int batchSize,
		int maxConcurrentRequests, int maxAttempts, Duration leaseDuration, Duration requestTimeout,
		Duration initialRetryDelay, Duration maximumRetryDelay, Map<String, Engine> engines) {

	public SearchSubmissionProperties {
		if (pollIntervalMs <= 0) {
			pollIntervalMs = 1000;
		}
		if (batchSize <= 0) {
			batchSize = 20;
		}
		if (maxConcurrentRequests <= 0) {
			maxConcurrentRequests = 4;
		}
		if (maxAttempts <= 0) {
			maxAttempts = 6;
		}
		leaseDuration = defaultDuration(leaseDuration, Duration.ofSeconds(30));
		requestTimeout = defaultDuration(requestTimeout, Duration.ofSeconds(10));
		if (leaseDuration.compareTo(requestTimeout) <= 0) {
			throw new IllegalStateException("leaseDuration must be longer than requestTimeout");
		}
		initialRetryDelay = defaultDuration(initialRetryDelay, Duration.ofSeconds(5));
		maximumRetryDelay = defaultDuration(maximumRetryDelay, Duration.ofMinutes(10));
		if (maximumRetryDelay.compareTo(initialRetryDelay) < 0) {
			throw new IllegalStateException("maximumRetryDelay must not be shorter than initialRetryDelay");
		}
		engines = copyMap(engines);
	}

	private static Duration defaultDuration(Duration value, Duration fallback) {
		if (value == null) {
			return fallback;
		}
		if (value.isZero() || value.isNegative()) {
			throw new IllegalStateException("search submission durations must be positive");
		}
		return value;
	}

	@Override
	public String toString() {
		return "SearchSubmissionProperties{pollingEnabled=" + pollingEnabled
				+ ", pollIntervalMs=" + pollIntervalMs
				+ ", batchSize=" + batchSize
				+ ", maxConcurrentRequests=" + maxConcurrentRequests
				+ ", maxAttempts=" + maxAttempts
				+ ", engines=[redacted]}";
	}

	public record Engine(boolean enabled, Map<String, String> settings, Map<String, Site> sites) {

		public Engine {
			settings = copyMap(settings);
			sites = copyMap(sites);
		}

		@Override
		public String toString() {
			return "Engine{enabled=" + enabled + ", settings=[redacted], sites=[redacted]}";
		}
	}

	public record Site(boolean enabled, Map<String, String> settings) {

		public Site {
			settings = copyMap(settings);
		}

		@Override
		public String toString() {
			return "Site{enabled=" + enabled + ", settings=[redacted]}";
		}
	}

	private static <T> Map<String, T> copyMap(Map<String, T> source) {
		return source == null ? Map.of() : Map.copyOf(source);
	}
}
