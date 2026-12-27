package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import nro.app.AccountLockManager;
import org.junit.jupiter.api.Test;

class AccountLockManagerTest {

    @Test
    void twentyVirtualThreadsMutuallyExcludeSameAccountAndEvictLocks() throws Exception {
        int threads = 20;
        int incrementsPerThread = 500;
        int[] nonAtomicCounter = {0};

        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(exec.submit(() -> {
                    try {
                        startGate.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    for (int i = 0; i < incrementsPerThread; i++) {
                        AccountLockManager.withAccountLock(777, () -> {
                            int v = nonAtomicCounter[0];
                            nonAtomicCounter[0] = v + 1;
                        });
                    }
                }));
            }
            startGate.countDown();
            for (Future<?> f : futures) {
                f.get(10, TimeUnit.SECONDS);
            }
        }

        assertEquals(threads * incrementsPerThread, nonAtomicCounter[0]);
        assertEquals(0, AccountLockManager.activeLockCount(), "Idle account locks must be evicted");
    }

    @Test
    void differentAccountsRunConcurrentlyWithoutBlockingEachOther() throws Exception {
        CountDownLatch bothEntered = new CountDownLatch(2);
        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<Boolean> f1 = exec.submit(() -> AccountLockManager.withAccountLock(101, () -> {
                bothEntered.countDown();
                try {
                    return bothEntered.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }));
            Future<Boolean> f2 = exec.submit(() -> AccountLockManager.withAccountLock(202, () -> {
                bothEntered.countDown();
                try {
                    return bothEntered.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }));
            assertTrue(f1.get(5, TimeUnit.SECONDS));
            assertTrue(f2.get(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void lockIsReentrantOnSameThread() {
        int result = AccountLockManager.withAccountLock(303, () ->
                AccountLockManager.withAccountLock(303, () -> 42));
        assertEquals(42, result);
    }
}
