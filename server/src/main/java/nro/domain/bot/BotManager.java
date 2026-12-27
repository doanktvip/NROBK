package nro.domain.bot;



import nro.utils.Functions;
import org.slf4j.LoggerFactory;
import java.util.ArrayList;
import java.util.List;
import nro.app.ServerManager;

public class BotManager implements Runnable {

    public static BotManager i;

    public List<Bot> bot = new ArrayList<>();

    public static BotManager gI() {
        if (i == null) {
            i = new BotManager();
        }
        return i;
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                long st = System.currentTimeMillis();

                for (Bot bot : new ArrayList<>(this.bot)) {
                    if (bot != null) {
                        bot.update();
                    }
                }

                long timeLeft = 150 - (System.currentTimeMillis() - st);
                if (timeLeft > 0) {
                    Functions.sleep(timeLeft);
                }
            } catch (Exception e) {
                LoggerFactory.getLogger(BotManager.class).error("Unhandled exception", e);
            }
        }
    }

}
