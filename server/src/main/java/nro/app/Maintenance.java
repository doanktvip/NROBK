package nro.app;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import nro.domain.common.Service;
import nro.utils.Logger;

/**
 * Dynamic server maintenance scheduler backed by {@link GameScheduler}.
 * Keeps {@link #isRunning} {@code false} during the countdown so game loops (e.g. BossBucket)
 * continue normally until shutdown actually begins.
 */
public class Maintenance {

    private static volatile Maintenance instance;

    public static volatile boolean isRunning = false;

    private volatile boolean countdownActive = false;
    private volatile int remainingSeconds = 0;
    private volatile int totalSeconds = 0;

    private ScheduledFuture<?> countdownTask;
    private Set<Integer> announcementMilestones = new HashSet<>();

    private Maintenance() {
    }

    public static Maintenance gI() {
        Maintenance current = instance;
        if (current == null) {
            synchronized (Maintenance.class) {
                current = instance;
                if (current == null) {
                    current = new Maintenance();
                    instance = current;
                }
            }
        }
        return current;
    }

    public boolean isCountdownActive() {
        return this.countdownActive;
    }

    public int getRemainingSeconds() {
        return this.remainingSeconds;
    }

    public int getTotalSeconds() {
        return this.totalSeconds;
    }

    public static Set<Integer> buildAnnouncementMilestones(int totalSeconds) {
        Set<Integer> milestones = new LinkedHashSet<>();
        if (totalSeconds <= 0) {
            return milestones;
        }
        for (int k = 0; k < 10; k++) {
            int milestone = (int) Math.round(totalSeconds * (10 - k) / 10.0);
            if (milestone > 0) {
                milestones.add(milestone);
            }
        }
        return milestones;
    }

    public static String formatRemainingTime(int seconds) {
        int safe = Math.max(0, seconds);
        if (safe >= 60) {
            int mins = safe / 60;
            int secs = safe % 60;
            return secs == 0 ? (mins + " phút") : (mins + " phút " + secs + " giây");
        }
        return safe + " giây";
    }

    public void startCountdown() {
        startOrUpdateSeconds(60);
    }

    public void startSeconds(int seconds) {
        startOrUpdateSeconds(seconds);
    }

    public synchronized void startOrUpdateSeconds(int seconds) {
        if (isRunning) {
            return;
        }
        cancelTaskLocked();
        int clamped = Math.max(1, seconds);
        this.totalSeconds = clamped;
        this.remainingSeconds = clamped;
        this.announcementMilestones = new HashSet<>(buildAnnouncementMilestones(clamped));
        this.countdownActive = true;
        Logger.log(Logger.YELLOW, "Đặt lịch bảo trì sau " + formatRemainingTime(clamped)
                + " (" + this.announcementMilestones.size() + " mốc thông báo).\n");
        this.countdownTask = GameScheduler.scheduleWithFixedDelay("maintenance-countdown", this::tick, 0L, 1000L);
    }

    public synchronized boolean cancel() {
        if (!this.countdownActive || isRunning) {
            return false;
        }
        cancelTaskLocked();
        this.countdownActive = false;
        this.remainingSeconds = 0;
        this.totalSeconds = 0;
        this.announcementMilestones.clear();
        String msg = "Lịch bảo trì máy chủ đã được hủy. Chúc các bạn chơi game vui vẻ!";
        broadcastSafe(msg);
        Logger.log(Logger.YELLOW, msg + "\n");
        return true;
    }

    public synchronized void startImmediately() {
        if (isRunning) {
            return;
        }
        cancelTaskLocked();
        this.countdownActive = false;
        this.remainingSeconds = 0;
        this.totalSeconds = 0;
        this.announcementMilestones.clear();
        isRunning = true;
        Logger.log(Logger.YELLOW, "BẮT ĐẦU BẢO TRÌ NGAY\n");
        ServerManager.gI().close();
    }

    private synchronized void tick() {
        if (!this.countdownActive || isRunning) {
            cancelTaskLocked();
            return;
        }
        int current = this.remainingSeconds;
        if (current <= 0) {
            cancelTaskLocked();
            this.countdownActive = false;
            this.remainingSeconds = 0;
            isRunning = true;
            Logger.log(Logger.YELLOW, "BẢO TRÌ BẮT ĐẦU\n");
            ServerManager.gI().close();
            return;
        }
        if (this.announcementMilestones.remove(current)) {
            sendRemainingTime(current);
        }
        this.remainingSeconds = current - 1;
    }

    private void cancelTaskLocked() {
        if (this.countdownTask != null) {
            this.countdownTask.cancel(false);
            this.countdownTask = null;
        }
    }

    private void sendRemainingTime(int sec) {
        String msg = "Hệ thống sẽ bảo trì sau " + formatRemainingTime(sec) + " nữa. Hãy thoát game để tránh mất dữ liệu.";
        broadcastSafe(msg);
        Logger.log(Logger.YELLOW, msg + "\n");
    }

    private void broadcastSafe(String msg) {
        try {
            Service.gI().sendThongBaoAllPlayer(msg);
        } catch (Exception ex) {
            Logger.logException(Maintenance.class, ex, "Failed to broadcast maintenance notice: " + msg);
        }
    }
}
