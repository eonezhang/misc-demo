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

	public interface JobControl {
		void pause();

		void resume();

		void close();
	}

	public synchronized JobControl schedule(String pluginId, PluginJob job) {
		long intervalMillis = job.interval().toMillis();
		if (intervalMillis < 1) {
			throw new IllegalArgumentException("Plugin job interval must be at least one millisecond");
		}
		Map<String, JobRegistration> pluginJobs = jobs.computeIfAbsent(pluginId, ignored -> new ConcurrentHashMap<>());
		if (pluginJobs.containsKey(job.id())) {
			throw new IllegalStateException("Duplicate job id '" + job.id() + "' for plugin " + pluginId);
		}
		JobRegistration registration = new JobRegistration(pluginId, job, timer);
		registration.future = timer.scheduleWithFixedDelay(registration::dispatch, 0, intervalMillis,
				TimeUnit.MILLISECONDS);
		pluginJobs.put(job.id(), registration);
		return new JobControl() {
			@Override
			public void pause() {
				pauseJob(pluginId, job.id());
			}

			@Override
			public void resume() {
				resumeJob(pluginId, job.id());
			}

			@Override
			public void close() {
				closeJob(pluginId, job.id());
			}
		};
	}

	private void pauseJob(String pluginId, String jobId) {
		JobRegistration registration = registration(pluginId, jobId);
		if (registration != null) {
			registration.pause(stopTimeout);
		}
	}

	private void resumeJob(String pluginId, String jobId) {
		JobRegistration registration = registration(pluginId, jobId);
		if (registration != null) {
			registration.resume();
		}
	}

	private void closeJob(String pluginId, String jobId) {
		JobRegistration registration = registration(pluginId, jobId);
		if (registration != null) {
			registration.finishClose();
			remove(registration);
		}
	}

	private synchronized JobRegistration registration(String pluginId, String jobId) {
		Map<String, JobRegistration> pluginJobs = jobs.get(pluginId);
		return pluginJobs == null ? null : pluginJobs.get(jobId);
	}

	private void unschedule(String pluginId, String jobId) {
		pauseJob(pluginId, jobId);
		closeJob(pluginId, jobId);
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
				registration.pause(stopTimeout);
				registration.finishClose();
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

	private static class JobRegistration {
		private final String pluginId;
		private final PluginJob job;
		private ScheduledFuture<?> future;
		private Thread runningThread;
		private Thread interruptedThread;
		private boolean running;
		private boolean closed;
		private boolean paused;

		private final ScheduledThreadPoolExecutor timer;

		private JobRegistration(String pluginId, PluginJob job, ScheduledThreadPoolExecutor timer) {
			this.pluginId = pluginId;
			this.job = job;
			this.timer = timer;
		}

		void dispatch() {
			synchronized (this) {
				if (closed || running || paused) {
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

		synchronized void pause(Duration timeout) {
			paused = true;
			if (future != null) {
				future.cancel(false);
			}
			if (runningThread != null && runningThread != interruptedThread) {
				runningThread.interrupt();
				interruptedThread = runningThread;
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

		synchronized void resume() {
			if (!closed && (future == null || future.isDone())) {
				paused = false;
				future = timer.scheduleWithFixedDelay(this::dispatch, 0, job.interval().toMillis(),
						TimeUnit.MILLISECONDS);
			}
		}

		synchronized void finishClose() {
			if (!paused || running) {
				throw new IllegalStateException("Plugin job has not drained: " + pluginId + "/" + job.id());
			}
			closed = true;
		}
	}
}