package nro.app;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Per-account reentrant lock manager with automatic reference-counted eviction
 * to prevent race conditions (double login, item dup, stuck sessions) without leaking memory.
 *
 * <p>Lock ordering invariant: {@code AccountLockManager -> player / inventory / zone}.
 */
public final class AccountLockManager {

    private static final ConcurrentHashMap<Integer, LockEntry> LOCKS = new ConcurrentHashMap<>();

    private AccountLockManager() {
    }

    private static final class LockEntry {
        final ReentrantLock lock = new ReentrantLock();
        int refCount = 0;
    }

    public static void withAccountLock(int accountId, Runnable action) {
        if (accountId <= 0) {
            action.run();
            return;
        }
        LockEntry entry = acquireEntry(accountId);
        entry.lock.lock();
        try {
            action.run();
        } finally {
            entry.lock.unlock();
            releaseEntry(accountId, entry);
        }
    }

    public static <T> T withAccountLock(int accountId, Supplier<T> action) {
        if (accountId <= 0) {
            return action.get();
        }
        LockEntry entry = acquireEntry(accountId);
        entry.lock.lock();
        try {
            return action.get();
        } finally {
            entry.lock.unlock();
            releaseEntry(accountId, entry);
        }
    }

    public static int activeLockCount() {
        return LOCKS.size();
    }

    private static LockEntry acquireEntry(int accountId) {
        return LOCKS.compute(accountId, (id, existing) -> {
            LockEntry entry = (existing != null) ? existing : new LockEntry();
            entry.refCount++;
            return entry;
        });
    }

    private static void releaseEntry(int accountId, LockEntry expected) {
        LOCKS.computeIfPresent(accountId, (id, current) -> {
            if (current != expected) {
                return current;
            }
            current.refCount--;
            return current.refCount <= 0 ? null : current;
        });
    }
}
