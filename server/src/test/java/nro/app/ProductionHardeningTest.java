package nro.app;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import nro.app.admin.LocalAdminApi;
import nro.db.repository.server.ConsignShopRepository;
import nro.domain.shop.consign.ConsignItem;
import nro.network.contract.ISession;
import nro.network.contract.ISessionAcceptHandler;
import nro.utils.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionHardeningTest {

    private int savedMaxPerIp = Manager.MAX_PER_IP;

    @AfterEach
    void tearDown() {
        ServerManager.CLIENTS.clear();
        Manager.MAX_PER_IP = savedMaxPerIp;
        PasswordUtil.setAllowPlaintextFallback(false);
    }

    @Test
    void clientsIpCounterHandlesConcurrencyAndEvictsOnDisconnect() throws Exception {
        ServerManager sm = new ServerManager();
        Manager.MAX_PER_IP = 5;
        String ip = "192.168.10.20";

        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger accepted = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    if (sm.canConnectWithIp(ip)) {
                        accepted.incrementAndGet();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        assertTrue(done.await(5, TimeUnit.SECONDS));
        pool.shutdownNow();

        assertEquals(5, accepted.get());
        assertEquals(5, ServerManager.CLIENTS.get(ip).get());

        for (int i = 0; i < 5; i++) {
            sm.disconnectByIp(ip);
        }
        assertNull(ServerManager.CLIENTS.get(ip), "IP entry must be evicted when count reaches 0");
    }

    @Test
    void onAcceptFailedDecrementsIpCounterAndEvictsKeyAtZero() {
        ServerManager sm = new ServerManager();
        Manager.MAX_PER_IP = 5;
        String ip = "10.0.0.42";

        ISessionAcceptHandler handler = new ISessionAcceptHandler() {
            @Override
            public boolean canAccept(String candidateIp) {
                return sm.canConnectWithIp(candidateIp);
            }

            @Override
            public void onAcceptFailed(String failedIp) {
                sm.disconnectByIp(failedIp);
            }

            @Override
            public void sessionInit(ISession session) {
            }

            @Override
            public void sessionDisconnect(ISession session) {
            }
        };

        assertTrue(handler.canAccept(ip));
        assertEquals(1, ServerManager.CLIENTS.get(ip).get());
        assertTrue(handler.canAccept(ip));
        assertEquals(2, ServerManager.CLIENTS.get(ip).get());

        handler.onAcceptFailed(ip);
        assertEquals(1, ServerManager.CLIENTS.get(ip).get());

        handler.onAcceptFailed(ip);
        assertNull(ServerManager.CLIENTS.get(ip), "IP entry must be evicted when onAcceptFailed brings count to 0");
    }

    @Test
    void localAdminApiClampAddIntPreventsOverflowAndUnderflow() {
        assertEquals(Integer.MAX_VALUE, LocalAdminApi.clampAddInt(Integer.MAX_VALUE - 10, 500));
        assertEquals(0, LocalAdminApi.clampAddInt(100, -500));
        assertEquals(150, LocalAdminApi.clampAddInt(100, 50));
        assertEquals(0, LocalAdminApi.clampAddInt(0, Integer.MIN_VALUE));
    }

    @Test
    void consignShopRepositoryRollsBackTransactionOnBatchFailure() {
        AtomicBoolean autoCommit = new AtomicBoolean(true);
        AtomicBoolean committed = new AtomicBoolean(false);
        AtomicBoolean rolledBack = new AtomicBoolean(false);
        AtomicBoolean deleted = new AtomicBoolean(false);

        Statement stmtProxy = (Statement) Proxy.newProxyInstance(
                Statement.class.getClassLoader(),
                new Class<?>[]{Statement.class},
                (proxy, method, args) -> {
                    if ("executeUpdate".equals(method.getName())) {
                        String sql = String.valueOf(args[0]);
                        assertTrue(sql.startsWith("DELETE FROM shop_ky_gui"), "Must use DELETE instead of TRUNCATE");
                        deleted.set(true);
                        return 1;
                    }
                    if ("close".equals(method.getName())) {
                        return null;
                    }
                    return defaultReturnValue(method.getReturnType());
                });

        PreparedStatement psProxy = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if ("executeBatch".equals(method.getName())) {
                        throw new SQLException("Simulated batch failure");
                    }
                    if ("close".equals(method.getName())) {
                        return null;
                    }
                    return defaultReturnValue(method.getReturnType());
                });

        Connection conProxy = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> autoCommit.get();
                    case "setAutoCommit" -> {
                        autoCommit.set((Boolean) args[0]);
                        yield null;
                    }
                    case "createStatement" -> stmtProxy;
                    case "prepareStatement" -> psProxy;
                    case "commit" -> {
                        committed.set(true);
                        yield null;
                    }
                    case "rollback" -> {
                        rolledBack.set(true);
                        yield null;
                    }
                    default -> defaultReturnValue(method.getReturnType());
                });

        List<ConsignItem> items = new ArrayList<>();
        items.add(new ConsignItem(1, (short) 457, 100, (byte) 0, 10, 0, 1, (byte) 0, List.of(), false));

        assertThrows(SQLException.class, () -> ConsignShopRepository.saveAll(conProxy, items));
        assertTrue(deleted.get());
        assertFalse(committed.get());
        assertTrue(rolledBack.get(), "Transaction must roll back when batch insert fails");
        assertTrue(autoCommit.get(), "autoCommit must be restored in finally");
    }

    @Test
    void passwordUtilUses16ByteSaltCapsIterationsAndDisablesPlaintextByDefault() {
        String hash = PasswordUtil.hashPassword("Str0ngP@ss!");
        String[] parts = hash.split("\\$", -1);
        assertEquals(4, parts.length);
        assertEquals("pbkdf2", parts[0]);
        assertEquals(32, parts[2].length(), "16-byte salt must encode to 32 hex chars");
        assertTrue(PasswordUtil.verifyPassword("Str0ngP@ss!", hash));
        assertFalse(PasswordUtil.verifyPassword("wrong", hash));

        String excessiveIterHash = "pbkdf2$2000000$" + parts[2] + "$" + parts[3];
        assertFalse(PasswordUtil.verifyPassword("Str0ngP@ss!", excessiveIterHash));

        PasswordUtil.setAllowPlaintextFallback(false);
        assertFalse(PasswordUtil.verifyPassword("plain123", "plain123"));
    }

    @Test
    void shutdownGracefullyIsIdempotent() throws Exception {
        ServerManager sm = new ServerManager();
        var closedField = ServerManager.class.getDeclaredField("closed");
        closedField.setAccessible(true);
        AtomicBoolean closed = (AtomicBoolean) closedField.get(sm);
        assertFalse(closed.get());
        // Pre-mark closed to verify second call is a pure no-op without invoking DB/GameScheduler teardown in unit test
        closed.set(true);
        assertFalse(sm.shutdownGracefully(false));
    }

    private static Object defaultReturnValue(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class || type == short.class || type == byte.class || type == long.class) {
            return 0;
        }
        return null;
    }
}
