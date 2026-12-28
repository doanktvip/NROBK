package nro.domain.player;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import nro.domain.event.giftcode.DailyGiftData;

/**
 * Persisted daily limits and anti-relog tracking mapped 1-1 to
 * {@code nrobakhi_sv1.player.data_daily_limit}.
 */
public class PlayerDailyLimit {

    public List<DailyGiftData> dailyGiftData = new ArrayList<>();
    public LocalDateTime lastCheckIn;
    public int timesPerDayBDKB;
    public long lastTimeJoinBDKB;
    public long lastTimeJoinCDRD;
    public long lastTimeJoinDT;
    public int timesPerDayCuuSat;
    public long lastTimeCuuSat;
    public int thachdauwhis;

    public PlayerDailyLimit() {
    }

    public void dispose() {
        if (dailyGiftData != null) {
            dailyGiftData.clear();
            dailyGiftData = null;
        }
        lastCheckIn = null;
    }
}
