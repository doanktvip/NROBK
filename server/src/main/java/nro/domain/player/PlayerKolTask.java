package nro.domain.player;

import java.time.YearMonth;

/**
 * Persisted state mapped 1-1 to {@code nrobakhi_sv1.player.kol_task_data}.
 * Extends {@link KOLProgressData} so all dynamic monthly progress, claims, and
 * legacy counters share a single unified model.
 */
public class PlayerKolTask extends KOLProgressData {

    public PlayerKolTask() {
        super();
    }

    public void resetDefaults() {
        resetForMonth(YearMonth.now().toString());
    }
}
