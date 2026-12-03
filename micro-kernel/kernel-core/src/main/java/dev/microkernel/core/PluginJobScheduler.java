package dev.microkernel.core;

import dev.microkernel.api.PluginJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public final class PluginJobScheduler implements AutoCloseable {
	private static final Logger logger = LoggerFactory.getLogger(PluginJobScheduler.class);
	private static final Duration STOP_TIMEOUT = Duration.ofSeconds(10);
	private final ScheduledThreadPoolExecutor timer = new ScheduledThreadPoolExecutor(1, Thread.ofPlatform()
			.daemon(true)
			.name("plugin-job-timer")
			.factory());
	private final Map<String, Map<String, JobRegistration>> jobs = new ConcurrentHashMap<>();
	private final Duration stopTimeout;

	public PluginJobScheduler() {
		this(STOP_TIMEOUT);
	}

	PluginJobScheduler(Duration stopTimeout) {
		this.stopTimeout = stopTimeout;
		timer.setRemoveOnCancelPolicy(true);
	}

	public synchronized Runnable schedule(String pluginId, PluginJob job) {
		long intervalMillis = job.interval().toMillis();
		if (intervalMillis < 1) {
			throw new IllegalArgumentException("Plugin job interval must be at least one millisecond");
		}
		Map<String, JobRegistration> pluginJobs = jobs.computeIfAbsent(pluginId, ignored -> new ConcurrentHashMap<>());
		if (pluginJobs.containsKey(job.id())) {
			throw new IllegalStateException("Duplicate job id '" + job.id() + "' for plugin " + pluginId);
		}
		JobRegistration registration = new JobRegistration(pluginId, job);
		registration.future = timer.scheduleWithFixedDelay(registration::dispatch, 0, intervalMillis,
				TimeUnit.MILLISECONDS);
		pluginJobs.put(job.id(), registration);
		return () -> unschedule(pluginId, job.id());
	}

	@Override
	public void close() {
		List<JobRegistration> registrations = new ArrayList<>();
		synchronized (this) {
			jobs.values().forEach(pluginJobs -> registrations.addAll(pluginJobs.values()));
		}
		RuntimeException failure = null;
		for (JobRegistration registration : registrations) {
			try {
				registration.close(stopTimeout);
				remove(registration);
			} catch (RuntimeException exception) {
				if (failure == null) {
					failure = exception;
				} else {
					failure.addSuppressed(exception);
				}
			}
		}
		timer.shutdownNow();
		timer.purge();
		if (failure != null) {
			throw failure;
		}
	}

	private void unschedule(String pluginId, String jobId) {
		JobRegistration registration;
		synchronized (this) {
			Map<String, JobRegistration> pluginJobs = jobs.get(pluginId);
			if (pluginJobs == null) {
				return;
			}
			registration = pluginJobs.get(jobId);
		}
		if (registration != null) {
			registration.close(stopTimeout);
			remove(registration);
		}
	}

	private synchronized void remove(JobRegistration registration) {
		Map<String, JobRegistration> pluginJobs = jobs.get(registration.pluginId);
		if (pluginJobs != null) {
			pluginJobs.remove(registration.job.id(), registration);
			if (pluginJobs.isEmpty()) {
				jobs.remove(registration.pluginId, pluginJobs);
			}
		}
	}

	private static void run(String pluginId, PluginJob job) {
		try {
			job.execute();
		} catch (RuntimeException exception) {
			logger.error("Plugin '{}' job '{}' failed", pluginId, job.id(), exception);
		}
	}

	private static final class JobRegistration {
		private final String pluginId;
		private final PluginJob job;
		private ScheduledFuture<?> future;
		private Thread runningThread;
		private boolean running;
		private boolean closed;

		private JobRegistration(String pluginId, PluginJob job) {
			this.pluginId = pluginId;
			this.job = job;
		}

		void dispatch() {
			synchronized (this) {
				if (closed || running) {
					return;
				}
				running = true;
				Thread thread = Thread.ofVirtual().name("plugin-job-" + pluginId + "-" + job.id()).unstarted(() -> {
					Thread current = Thread.currentThread();
					ClassLoader previous = current.getContextClassLoader();
					current.setContextClassLoader(job.getClass().getClassLoader());
					try {
						run(pluginId, job);
					} finally {
						current.setContextClassLoader(previous);
						complete();
					}
				});
				runningThread = thread;
				thread.start();
			}
		}

		private synchronized void complete() {
			running = false;
			runningThread = null;
			notifyAll();
		}

		synchronized void close(Duration timeout) {
			closed = true;
			if (future != null) {
				future.cancel(false);
			}
			if (runningThread != null) {
				runningThread.interrupt();
			}
			long deadline = System.nanoTime() + timeout.toNanos();
			while (running) {
				long remaining = deadline - System.nanoTime();
				if (remaining <= 0) {
					throw new IllegalStateException("Timed out waiting for plugin job to finish: " + pluginId + "/" + job.id());
				}
				try {
					wait(Math.max(1, TimeUnit.NANOSECONDS.toMillis(remaining)));
				} catch (InterruptedException exception) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException("Interrupted while stopping plugin job: " + pluginId + "/" + job.id(),
							exception);
				}
			}
		}
	}
}