package nro.network;


import org.slf4j.LoggerFactory;
import java.net.Socket;

import nro.domain.player.Player;
import nro.app.Controller;
import nro.data.DataGame;
import nro.db.repository.server.PlayerRepository;
import nro.domain.item.Item;
import java.io.IOException;
import nro.app.AccountLockManager;
import nro.app.Client;
import nro.app.Maintenance;
import nro.app.Manager;
import nro.domain.player.system.AntiLogin;
import nro.domain.common.Service;
import nro.utils.Logger;
import nro.utils.TimeUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class MySession extends Session {

    private static final Map<String, AntiLogin> ANTILOGIN = new HashMap<>();
    public Player player;

    public byte timeWait = 100;
    public boolean sentKey;

    public static final byte[] KEYS = {0};
    public byte curR, curW;

    public String ipAddress;
    public boolean isAdmin;
    public int userId;
    public String uu;
    private final AtomicBoolean clientRemoved = new AtomicBoolean(false);

    public int typeClient;
    public byte zoomLevel;

    public long lastTimeLogout;
    public boolean joinedGame;

    public long lastTimeReadMessage;

    public boolean actived;

    public boolean check;

    public int goldBar;
    public long gold;
    public int eventPoint;
    public List<Item> itemsReward;
    public String dataReward;
    public boolean is_gift_box;
    public double bdPlayer;

    public int version;
    public int vnd;
    public int tongnap;
    public int vip;
    public int luotquay;

    public boolean finishUpdate;
    public boolean sentInfo = false;

    public MySession(Socket socket) {
        super(socket);
        ipAddress = socket.getInetAddress().getHostAddress();
    }

    @Override
    public void sendKey() throws Exception {
        super.sendKey();
        this.startSend();
    }

    public void sendSessionKey() {
        Message msg = new Message(-27);
        try {
            msg.writer().writeByte(KEYS.length);
            msg.writer().writeByte(KEYS[0]);
            for (int i = 1; i < KEYS.length; i++) {
                msg.writer().writeByte(KEYS[i] ^ KEYS[i - 1]);
            }
            this.sendMessage(msg);
            msg.cleanup();
            sentKey = true;
        } catch (IOException e) {
        }
    }

    public boolean markClientRemoved() {
        return this.clientRemoved.compareAndSet(false, true);
    }

    public void enterWorldAfterCharCreation() {
        if (this.userId <= 0 || this.uu == null || this.uu.isBlank() || this.player != null) {
            return;
        }
        AccountLockManager.withAccountLock(this.userId, () -> {
            if (this.player != null) {
                return;
            }
            Player pl = null;
            try {
                long st = System.currentTimeMillis();
                pl = PlayerRepository.loginAuthenticated(this);
                attachPlayerToSession(pl, st);
            } catch (Exception e) {
                LoggerFactory.getLogger(MySession.class).error("Error entering world after char creation", e);
                if (pl != null) {
                    pl.dispose();
                }
            }
        });
    }

    public void login(String username, String password) {
        AntiLogin al = ANTILOGIN.get(this.ipAddress);
        if (al == null) {
            al = new AntiLogin();
            ANTILOGIN.put(this.ipAddress, al);
        }
        if (!al.canLogin()) {
            Service.gI().sendThongBaoOK(this, al.getNotifyCannotLogin());
            return;
        }

        if (Manager.LOCAL) {
            Service.gI().sendThongBaoOK(this, "Server này chỉ để lưu dữ liệu\nVui lòng qua server khác");
            return;
        }
        if (Maintenance.isRunning) {
            Service.gI().sendThongBaoOK(this, "Server đang trong thời gian bảo trì, vui lòng quay lại sau");
            return;
        }
        if (!this.isAdmin && Client.gI().getPlayers().size() >= Manager.MAX_PLAYER) {
            Service.gI().sendThongBaoOK(this, "Máy chủ hiện đang quá tải, "
                    + "cư dân vui lòng di chuyển sang máy chủ khác.");
            return;
        }
        if (this.player == null) {
            Player pl = null;
            try {
                long st = System.currentTimeMillis();
                this.uu = username;
                pl = PlayerRepository.login(this, password, al);
                attachPlayerToSession(pl, st);
            } catch (Exception e) {
                LoggerFactory.getLogger(MySession.class).error("Unhandled exception", e);
                if (pl != null) {
                    pl.dispose();
                }
            }
        }
    }

    private void attachPlayerToSession(Player pl, long startTimeMs) {
        if (pl == null) {
            return;
        }
        AccountLockManager.withAccountLock(this.userId, () -> {
            DataGame.sendSmallVersion(this);
            DataGame.sendBgItemVersion(this);
            DataGame.sendVersionGame(this);
            DataGame.sendDataItemBG(this);

            this.timeWait = 0;
            this.joinedGame = true;
            pl.nPoint.calPoint();
            pl.nPoint.setHp(pl.nPoint.hp);
            pl.nPoint.setMp(pl.nPoint.mp);
            pl.zone.addPlayer(pl);
            if (pl.pet != null) {
                pl.pet.nPoint.calPoint();
                pl.pet.nPoint.setHp(pl.pet.nPoint.hp);
                pl.pet.nPoint.setMp(pl.pet.nPoint.mp);
            }

            pl.setSession(this);
            Client.gI().put(pl);
            this.player = pl;
            this.sentInfo = false;
            Logger.log("[" + TimeUtil.getCurrHour() + ":" + TimeUtil.getCurrMin() + "] - Player Login: "
                    + this.player.name + ": " + (System.currentTimeMillis() - startTimeMs) + " ms\n");
            if (this.player.notify != null && !this.player.notify.equals("null") && !this.player.notify.isEmpty()) {
                Service.gI().sendThongBao(this.player, this.player.notify);
                this.player.notify = null;
            }
        });
    }
}
