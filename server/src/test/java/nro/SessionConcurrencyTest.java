package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import nro.network.Session;
import org.junit.jupiter.api.Test;

class SessionConcurrencyTest {

    private static final class TestSession extends Session {
        final AtomicInteger cleanupCalls = new AtomicInteger(0);

        TestSession() {
            super();
        }

        @Override
        protected void onDisconnect() {
            cleanupCalls.incrementAndGet();
        }
    }

    @Test
    void concurrentDisconnectCallsRunCleanupExactlyOnce() throws Exception {
        TestSession session = new TestSession();
        assertTrue(session.isConnected());
        assertFalse(session.isDisconnected());

        int threads = 20;
        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(exec.submit(() -> {
                    try {
                        startGate.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    session.disconnect();
                }));
            }
            startGate.countDown();
            for (Future<?> f : futures) {
                f.get(5, TimeUnit.SECONDS);
            }
        }

        assertEquals(1, session.cleanupCalls.get(), "onDisconnect cleanup must execute exactly once");
        assertTrue(session.isDisconnected());
        assertFalse(session.isConnected());
    }
}
