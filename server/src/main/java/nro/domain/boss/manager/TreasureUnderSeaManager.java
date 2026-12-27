package nro.domain.boss.manager;


import org.slf4j.LoggerFactory;
import nro.domain.boss.Boss;
import nro.app.Maintenance;
import nro.utils.Functions;

public class TreasureUnderSeaManager extends BossManager {

    private static TreasureUnderSeaManager instance;

    public static TreasureUnderSeaManager gI() {
        if (instance == null) {
            instance = new TreasureUnderSeaManager();
        }
        return instance;
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning) {
            try {
                long st = System.currentTimeMillis();
                for (int i = this.bosses.size() - 1; i >= 0; i--) {
                    if (i < this.bosses.size()) {
                        Boss boss = this.bosses.get(i);
                        try {
                            boss.update();
                        } catch (Exception e) {
                            LoggerFactory.getLogger(TreasureUnderSeaManager.class).error("Unhandled exception", e);
                            try {
                                removeBoss(boss);
                            } catch (Exception ex) {
                            }
                        }
                    }
                }
                Functions.sleep(Math.max(150 - (System.currentTimeMillis() - st), 10));
            } catch (Exception e) {
                LoggerFactory.getLogger(TreasureUnderSeaManager.class).error("Unhandled exception", e);
            }
        }
    }
}
