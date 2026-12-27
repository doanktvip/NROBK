package nro.app;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Centralized lifecycle-managed concurrency scheduler using Java 21 Virtual Threads
 * and a dedicated {@link ScheduledExecutorService}.
 */
public final class GameScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(GameScheduler.class);

    private static final ExecutorService VIRTUAL_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    private static final ScheduledExecutorService SCHEDULED_EXECUTOR = Executors.newScheduledThreadPool(
            Math.max(2, Runtime.getRuntime().availableProcessors() / 2),
            r -> {
                Thread t = new Thread(r, "NroBaKhi-Scheduler");
                t.setDaemon(true);
                return t;
            }
    );

    private GameScheduler() {
    }

    /**
     * Execute a task on a managed Java 21 virtual thread with uncaught exception logging.
     */
    public static void runVirtual(String taskName, Runnable task) {
        VIRTUAL_EXECUTOR.submit(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                LOG.error("Uncaught exception in virtual task [{}]", taskName, ex);
            }
        });
    }

    /**
     * Schedule a one-shot delayed task (non-blocking alternative to Thread.sleep).
     */
    public static ScheduledFuture<?> schedule(String taskName, Runnable task, long delayMs) {
        return SCHEDULED_EXECUTOR.schedule(() -> runVirtual(taskName, task), Math.max(0L, delayMs), TimeUnit.MILLISECONDS);
    }

    /**
     * Schedule a fixed-delay repeating task.
     */
    public static ScheduledFuture<?> scheduleWithFixedDelay(String taskName, Runnable task, long initialDelayMs, long delayMs) {
        return SCHEDULED_EXECUTOR.scheduleWithFixedDelay(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                LOG.error("Uncaught exception in scheduled task [{}]", taskName, ex);
            }
        }, Math.max(0L, initialDelayMs), Math.max(1L, delayMs), TimeUnit.MILLISECONDS);
    }

    /**
     * Gracefully shut down all managed executors on server stop.
     */
    public static void shutdown() {
        SCHEDULED_EXECUTOR.shutdown();
        VIRTUAL_EXECUTOR.shutdown();
        try {
            if (!SCHEDULED_EXECUTOR.awaitTermination(5, TimeUnit.SECONDS)) {
                SCHEDULED_EXECUTOR.shutdownNow();
            }
            if (!VIRTUAL_EXECUTOR.awaitTermination(5, TimeUnit.SECONDS)) {
                VIRTUAL_EXECUTOR.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            SCHEDULED_EXECUTOR.shutdownNow();
            VIRTUAL_EXECUTOR.shutdownNow();
        }
    }
}
