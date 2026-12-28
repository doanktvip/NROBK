package nro.app;

import java.time.LocalTime;
import java.util.concurrent.ScheduledFuture;
import nro.domain.common.Service;
import nro.utils.Logger;
import org.slf4j.LoggerFactory;

/**
 *
 * @author By Mr Blue
 *
 */

public class AutoMaintenance {

    public static volatile boolean AutoMaintenance = false;
    public static final int hours = 4;
    public static final int mins = 30;
    private static volatile AutoMaintenance instance;
    public static volatile boolean isRunning;

    private long lastAnnouncementTime = 0L;
    private boolean hasResetAfterMaintenance = false;
    private boolean hasAnnounced = false;
    private long announceStartTime = 0L;
    private ScheduledFuture<?> scheduledTask;

    public static AutoMaintenance gI() {
        if (instance == null) {
            synchronized (AutoMaintenance.class) {
                if (instance == null) {
                    instance = new AutoMaintenance();
                }
            }
        }
        return instance;
    }

    public synchronized void start() {
        if (this.scheduledTask != null && !this.scheduledTask.isDone()) {
            return;
        }
        this.scheduledTask = GameScheduler.scheduleWithFixedDelay("auto-maintenance", this::tick, 1000L, 1000L);
    }

    public synchronized void stop() {
        if (this.scheduledTask != null) {
            this.scheduledTask.cancel(false);
            this.scheduledTask = null;
        }
    }

    private void tick() {
        if (!AutoMaintenance) {
            return;
        }
        try {
            LocalTime currentTime = LocalTime.now();
            LocalTime maintenanceTime = LocalTime.of(hours, mins);
            LocalTime maintenanceEndTime = maintenanceTime.plusMinutes(5);

            // Nếu thời gian nằm trong khoảng bảo trì
            if (!hasAnnounced && currentTime.isAfter(maintenanceTime.minusSeconds(1)) && currentTime.isBefore(maintenanceEndTime)) {
                announceStartTime = System.currentTimeMillis();
                hasAnnounced = true;
                hasResetAfterMaintenance = false; // Reset lại flag reset khi bắt đầu lại
                Logger.log(Logger.PURPLE, "Bắt đầu đếm ngược bảo trì (5 phút)");
            }

            if (hasAnnounced) {
                long elapsed = System.currentTimeMillis() - announceStartTime;
                long totalWait = 5 * 60 * 1000L;
                long remainingMs = Math.max(0L, totalWait - elapsed);

                long remainingSeconds = remainingMs / 1000;
                long minutesLeft = remainingSeconds / 60;
                long secondsLeft = remainingSeconds % 60;

                if (lastAnnouncementTime == 0 || System.currentTimeMillis() - lastAnnouncementTime >= 15_000) {
                    Service.gI().sendThongBaoAllPlayer(
                            String.format("Máy chủ sẽ bảo trì trong %d phút %d giây nữa. Vui lòng thoát game để tránh mất dữ liệu.",
                                    minutesLeft, secondsLeft));
                    Logger.log(Logger.PURPLE, "Thông báo bảo trì tự động đã gửi.");
                    lastAnnouncementTime = System.currentTimeMillis();
                }

                if (elapsed >= totalWait) {
                    if (!Maintenance.isRunning && !isRunning) {
                        Logger.log(Logger.PURPLE, "Đang tiến hành quá trình bảo trì tự động...");
                        Maintenance.gI().startCountdown();
                        isRunning = true;
                        AutoMaintenance = false;
                    }
                }
            }

            // Reset sau bảo trì - CHẶN LOG SPAM
            if (currentTime.isAfter(maintenanceEndTime) && !hasResetAfterMaintenance) {
                hasAnnounced = false;
                lastAnnouncementTime = 0;
                isRunning = false;
                hasResetAfterMaintenance = true; // Đánh dấu đã reset
                Logger.log(Logger.PURPLE, "Reset AutoMaintenance sau thời gian bảo trì.\n");
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(AutoMaintenance.class).error("Error in AutoMaintenance tick", e);
        }
    }
}
