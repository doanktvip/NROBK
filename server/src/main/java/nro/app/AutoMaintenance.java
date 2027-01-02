package nro.app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ScheduledFuture;
import java.util.regex.Pattern;
import nro.db.pool.CommonDataSource;
import nro.utils.Logger;
import org.slf4j.LoggerFactory;

/**
 * Daily auto-maintenance scheduler configured dynamically from {@code nrobakhi_common.servers}
 * and hot-updated via {@code LocalAdminApi}.
 */
public class AutoMaintenance {

    private static final Pattern HHMM_PATTERN = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final DateTimeFormatter HHMM_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private static volatile AutoMaintenance instance;

    private volatile boolean enabled = false;
    private volatile LocalTime scheduledTime = LocalTime.of(4, 30);
    private volatile int countdownSeconds = 60;
    private volatile LocalDate lastTriggeredDate = null;

    private ScheduledFuture<?> scheduledTask;

    private AutoMaintenance() {
    }

    public static AutoMaintenance gI() {
        AutoMaintenance current = instance;
        if (current == null) {
            synchronized (AutoMaintenance.class) {
                current = instance;
                if (current == null) {
                    current = new AutoMaintenance();
                    instance = current;
                }
            }
        }
        return current;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public synchronized void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getScheduledTimeString() {
        LocalTime time = this.scheduledTime;
        return time != null ? time.format(HHMM_FORMATTER) : "04:30";
    }

    public int getCountdownSeconds() {
        return this.countdownSeconds;
    }

    public synchronized void configure(boolean enabled, String hhmm, int countdownSeconds) {
        this.countdownSeconds = Math.max(10, Math.min(86400, countdownSeconds));
        if (hhmm != null && !hhmm.isBlank()) {
            String trimmed = hhmm.trim();
            if (HHMM_PATTERN.matcher(trimmed).matches()) {
                this.scheduledTime = LocalTime.parse(trimmed, HHMM_FORMATTER);
                this.enabled = enabled;
            } else {
                LoggerFactory.getLogger(AutoMaintenance.class)
                        .warn("Invalid auto_maintenance_time '{}'; keeping {} and disabling auto-maintenance.",
                                trimmed, getScheduledTimeString());
                this.enabled = false;
            }
        } else {
            this.enabled = enabled && this.scheduledTime != null;
        }
    }

    public void loadFromDatabase(int serverId) {
        String sql = "SELECT maintenance_seconds, auto_maintenance_enabled, auto_maintenance_time "
                + "FROM servers WHERE id = ? LIMIT 1";
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, serverId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int sec = rs.getInt("maintenance_seconds");
                    boolean autoEnabled = rs.getInt("auto_maintenance_enabled") == 1;
                    String autoTime = rs.getString("auto_maintenance_time");
                    configure(autoEnabled, autoTime, sec > 0 ? sec : 60);
                    Logger.log(Logger.PURPLE, "AutoMaintenance loaded from DB: enabled=" + this.enabled
                            + ", time=" + getScheduledTimeString()
                            + ", countdown=" + this.countdownSeconds + "s.\n");
                }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(AutoMaintenance.class)
                    .warn("Unable to load AutoMaintenance config for server {}: {}", serverId, e.getMessage());
        }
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
        if (!this.enabled || Maintenance.gI().isCountdownActive() || Maintenance.isRunning) {
            return;
        }
        try {
            LocalDate today = LocalDate.now();
            LocalTime now = LocalTime.now();
            LocalTime target = this.scheduledTime;
            if (target == null) {
                return;
            }
            if (!today.equals(this.lastTriggeredDate)
                    && now.getHour() == target.getHour()
                    && now.getMinute() == target.getMinute()) {
                this.lastTriggeredDate = today;
                Logger.log(Logger.PURPLE, "Kích hoạt bảo trì tự động lúc " + getScheduledTimeString()
                        + " (đếm ngược " + this.countdownSeconds + "s).\n");
                Maintenance.gI().startOrUpdateSeconds(this.countdownSeconds);
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(AutoMaintenance.class).error("Error in AutoMaintenance tick", e);
        }
    }
}
