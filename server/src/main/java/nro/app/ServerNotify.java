package nro.app;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ScheduledFuture;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.network.Message;
import nro.utils.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 *
 * @author By Mr Blue
 * 
 */

public class ServerNotify {

    private static final Logger LOG = LoggerFactory.getLogger(ServerNotify.class);

    private long lastTimeGK;

    private final Queue<String> notifies;
    private ScheduledFuture<?> scheduledTask;

    private static volatile ServerNotify i;

    private ServerNotify() {
        this.notifies = new ConcurrentLinkedQueue<>();
        this.start();
    }

    public static ServerNotify gI() {
        if (i == null) {
            synchronized (ServerNotify.class) {
                if (i == null) {
                    i = new ServerNotify();
                }
            }
        }
        return i;
    }

    public synchronized void start() {
        if (this.scheduledTask != null && !this.scheduledTask.isDone()) {
            return;
        }
        this.scheduledTask = GameScheduler.scheduleWithFixedDelay("server-notify", this::tick, 1000L, 1000L);
    }

    public synchronized void stop() {
        if (this.scheduledTask != null) {
            this.scheduledTask.cancel(false);
            this.scheduledTask = null;
        }
    }

    private void tick() {
        if (Maintenance.isRunning) {
            stop();
            return;
        }
        try {
            String text;
            while ((text = notifies.poll()) != null) {
                thongBao(text);
            }
            if (Util.canDoWithTime(this.lastTimeGK, 500_000L)) {
                thongBao("Chào mừng bạn đã đến server Ngọc Rồng Online");
                this.lastTimeGK = System.currentTimeMillis();
            }
        } catch (Exception e) {
            LOG.warn("Error in ServerNotify scheduled tick", e);
        }
    }

    private void thongBao(String text) {
        if (text == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(93);
            msg.writer().writeUTF(text);
            Service.gI().sendMessAllPlayer(msg);
        } catch (Exception e) {
            LOG.warn("Failed to broadcast server notification '{}'", text, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void notify(String text) {
        if (text != null) {
            this.notifies.offer(text);
        }
    }

    public void sendNotifyTab(Player player) {
        if (player == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(50);
            msg.writer().writeByte(10);
            for (int idx = 0; idx < Manager.NOTIFY.size(); idx++) {
                String entry = Manager.NOTIFY.get(idx);
                if (entry == null) {
                    continue;
                }
                String[] arr = entry.split("<>", 2);
                String title = arr.length > 0 ? arr[0] : "";
                String body = arr.length > 1 ? arr[1] : "";
                msg.writer().writeShort(idx);
                msg.writer().writeUTF(title);
                msg.writer().writeUTF(body);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            LOG.warn("Failed to send notify tab to player {}", player.name, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
}
