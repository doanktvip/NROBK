package nro.domain.pvp;


import org.slf4j.LoggerFactory;
import nro.domain.player.Player;
import nro.utils.Functions;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PVPManager implements Runnable {

    private static PVPManager i;
    private ArrayList<PVP> pvps;
    private boolean isRunning;
    private ExecutorService executor = Executors.newSingleThreadExecutor();

    public static PVPManager gI() {
        if (i == null) {
            i = new PVPManager();
        }
        return i;
    }

    public PVPManager() {
        this.pvps = new ArrayList<>();
        this.isRunning = true;
        executor.submit(this); 
    }

    public void removePVP(PVP pvp) {
        this.pvps.remove(pvp);
    }

    public void addPVP(PVP pvp) {
        this.pvps.add(pvp);
    }

    public PVP getPVP(Player player) {
        for (PVP pvp : this.pvps) {
            if (pvp.p1.equals(player) || pvp.p2.equals(player)) {
                return pvp;
            }
        }
        return null;
    }

    @Override
    public void run() {
        this.update();
    }

    private void update() {
        while (isRunning) {
            try {
                long st = System.currentTimeMillis();
                for (PVP pvp : pvps) {
                    pvp.update();
                }
                Functions.sleep(Math.max(1000 - (System.currentTimeMillis() - st), 10));
            } catch (Exception e) {
                LoggerFactory.getLogger(PVPManager.class).error("Unhandled exception", e);
            }
        }
    }

    public void stop() {
        this.isRunning = false;
        executor.shutdownNow();
    }

}
