package nro.domain.event.shenron;


import org.slf4j.LoggerFactory;
import nro.utils.Functions;
import nro.utils.Util;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import nro.app.GameScheduler;
import nro.app.Maintenance;

public class ShenronEventManager implements Runnable {

    private static ShenronEventManager instance;
    private long lastUpdate;
    private static final List<ShenronEvent> list = new ArrayList<>();
    private volatile boolean isRunning;
    private final AtomicBoolean started = new AtomicBoolean(false);

    public static ShenronEventManager gI() {
        if (instance == null) {
            instance = new ShenronEventManager();
        }
        return instance;
    }

    private ShenronEventManager() {
        isRunning = true;
        GameScheduler.runVirtual("ShenronEventManager", this);
    }

    @Override
    public void run() {
        if (!started.compareAndSet(false, true)) {
            return;
        }
        while (isRunning && !Maintenance.isRunning) {
            try {
                long start = System.currentTimeMillis();
                update();
                long timeUpdate = System.currentTimeMillis() - start;
                Functions.sleep(Math.max(1000 - timeUpdate, 10));
            } catch (Exception ex) {
                LoggerFactory.getLogger(ShenronEventManager.class).error("Unhandled exception", ex);
            }
        }
    }

    public void update() {
        if (Util.canDoWithTime(lastUpdate, 1000)) {
            lastUpdate = System.currentTimeMillis();
            List<ShenronEvent> listCopy = new ArrayList<>(list);
            for (ShenronEvent se : listCopy) {
                try {
                    se.update();
                } catch (Exception e) {
                    LoggerFactory.getLogger(ShenronEventManager.class).error("Unhandled exception", e);
                }
            }
            listCopy.clear();
        }
    }

    public void add(ShenronEvent se) {
        list.add(se);
    }

    public void remove(ShenronEvent se) {
        list.remove(se);
    }

    public void stop() {
        isRunning = false;
    }
}
