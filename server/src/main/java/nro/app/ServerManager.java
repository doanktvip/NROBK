package nro.app;


import nro.app.admin.LocalAdminApi;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import nro.db.repository.server.HistoryTransactionRepository;
import nro.domain.player.Player;
import nro.domain.boss.manager.BossManager;
import nro.domain.boss.manager.OtherBossManager;
import nro.domain.boss.manager.TreasureUnderSeaManager;
import nro.domain.boss.manager.SnakeWayManager;
import nro.domain.boss.manager.RedRibbonHQManager;
import nro.domain.boss.manager.GasDestroyManager;
import nro.domain.boss.manager.YardartManager;
import nro.domain.boss.manager.SkillSummonedManager;
import nro.network.contract.ISession;
import nro.network.Network;
import nro.network.MyKeyHandler;
import nro.network.MySession;
import nro.domain.dungeon.NgocRongNamecService;
import nro.utils.Logger;
import nro.utils.TimeUtil;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import nro.domain.pvp.tournament.The23rdMartialArtCongressManager;
import nro.domain.pvp.tournament.DeathOrAliveArenaManager;
import nro.domain.pvp.tournament.WorldMartialArtsTournamentManager;
import nro.network.MessageSendCollect;
import nro.domain.pvp.tournament.SuperRankManager;
import nro.network.contract.ISessionAcceptHandler;
import nro.domain.boss.manager.BrolyManager;
import nro.domain.event.EventManager;
import nro.domain.bot.BotManager;
import nro.domain.boss.manager.FinalBossManager;
import nro.domain.event.shenron.ShenronEventManager;
import nro.domain.event.minigame.ChonAiDay_Gem;
import nro.domain.event.minigame.ChonAiDay_Gold;
import nro.domain.event.minigame.ConSoMayManGem;
import nro.domain.event.minigame.ConSoMayManGold;
import nro.domain.clan.ClanService;
import nro.domain.task.TaskService;
import nro.domain.shop.consign.ConsignShopManager;

/**
 *
 * @author By Mr Blue
 *
 */
public class ServerManager {

    public static String timeStart;
    public static final Map<Object, Object> CLIENTS = new HashMap<>();
    public static String NAME_SERVER = "Ngọc Rồng Onlime";
    public static String DOMAIN = "Server 1";
    public static String NAME = "Ngọc Rồng Online";
    public static String IP = "36.50.135.149";
    public static int PORT = 14445;
    public static int EVENT_SEVER = 0;
    private static ServerManager instance;
    public static boolean isRunning;
    private ScheduledExecutorService topUpdater;

    public void init() {
        Manager.gI();
        //TaskService.gI().loadTask();
        HistoryTransactionRepository.deleteHistory();
    }

    public static ServerManager gI() {
        if (instance == null) {
            instance = new ServerManager();
            instance.init();
        }
        return instance;
    }

    public static void main(String[] args) {
        try {
            timeStart = TimeUtil.getTimeNow("dd/MM/yyyy HH:mm:ss");
            GameScheduler.runVirtual("ServerMain", () -> {
                try {
                    ServerManager.gI().run();
                } catch (Exception e) {
                    Logger.logException(ServerManager.class, e);
                }
            });

            activeCommandLine();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
    }

    public static void logException(Class<?> clazz, Exception e) {
        LoggerFactory.getLogger(ServerManager.class).error("{}", (Object) ("Lỗi tại " + clazz.getSimpleName() + ": " + e.getMessage()));
        LoggerFactory.getLogger(ServerManager.class).error("Unhandled exception", e);
    }

    public void run() {
        try {
            isRunning = true;
            activeServerSocket();
            LocalAdminApi.gI().start();

            // Gửi các nhiệm vụ cập nhật theo từng dịch vụ
            GameScheduler.runVirtual("Update NRNM", NgocRongNamecService.gI());
            GameScheduler.runVirtual("Update Super Rank", SuperRankManager.gI());
            GameScheduler.runVirtual("Update DHVT23", The23rdMartialArtCongressManager.gI());
            GameScheduler.runVirtual("Update Võ Đài Sinh Tử", DeathOrAliveArenaManager.gI());
            GameScheduler.runVirtual("Update WMAT", WorldMartialArtsTournamentManager.gI());
            AutoMaintenance.AutoMaintenance = true;
            AutoMaintenance.gI().start();
            GameScheduler.runVirtual("Update Shenron", ShenronEventManager.gI());

            BossManager.gI().loadBoss();
            Manager.MAPS.forEach(nro.domain.world.map.Map::initBoss);
            EventManager.gI().init();

            GameScheduler.runVirtual("Update boss", BossManager.gI());
            GameScheduler.runVirtual("Update yardart boss", YardartManager.gI());
            GameScheduler.runVirtual("Update final boss", FinalBossManager.gI());
            GameScheduler.runVirtual("Update skill-summoned boss", SkillSummonedManager.gI());
            GameScheduler.runVirtual("Update broly boss", BrolyManager.gI());
            GameScheduler.runVirtual("Update other boss", OtherBossManager.gI());
            GameScheduler.runVirtual("Update red ribbon hq boss", RedRibbonHQManager.gI());
            GameScheduler.runVirtual("Update treasure under sea boss", TreasureUnderSeaManager.gI());
            GameScheduler.runVirtual("Update snake way boss", SnakeWayManager.gI());
            GameScheduler.runVirtual("Update gas destroy boss", GasDestroyManager.gI());

            GameScheduler.runVirtual("Thread Bot Game", BotManager.gI());
            GameScheduler.runVirtual("Thread MiniGame", ChonAiDay_Gem.gI());
            GameScheduler.runVirtual("Thread MiniGame", ChonAiDay_Gold.gI());
            GameScheduler.runVirtual("ConSoMayManGoldThread", ConSoMayManGold.gI());
            GameScheduler.runVirtual("ConSoMayManGemThread", ConSoMayManGem.gI());

            startTopUpdater();
        } catch (Exception e) {
            Logger.logException(this.getClass(), e);
        }
    }

    private void startTopUpdater() {
        topUpdater = Executors.newSingleThreadScheduledExecutor();
        topUpdater.scheduleAtFixedRate(() -> {
            if (shouldUpdateTop()) {
                updateTop();
                Manager.resetTopFlags();
            }
        }, 0, 3000, TimeUnit.MILLISECONDS);
    }

    private boolean shouldUpdateTop() {
        return Manager.isTopMaydamChanged
                || Manager.isTopSukienChanged
                || Manager.isTopSukien1Changed
                || Manager.isTopSukien2Changed
                || Manager.isTopWhisChanged;
    }

    private void stopTopUpdater() {
        if (topUpdater != null && !topUpdater.isShutdown()) {
            topUpdater.shutdown();
            LoggerFactory.getLogger(ServerManager.class).info("{}", (Object) ("Top updater stopped."));
        }
    }

    private void updateTop() {
        Manager.resetTopFlags();
    }

    public void activeServerSocket() {
        try {
            Network.gI().init().setAcceptHandler(new ISessionAcceptHandler() {
                @Override
                public void sessionInit(ISession is) {
                    if (!canConnectWithIp(is.getIP())) {
                        is.disconnect();
                        return;
                    }
                    is.setMessageHandler(Controller.gI())
                            .setSendCollect(new MessageSendCollect())
                            .setKeyHandler(new MyKeyHandler())
                            .startCollect();
                }

                @Override
                public void sessionDisconnect(ISession session) {
                    if (session instanceof MySession mySession) {
                        Client.gI().kickSession(mySession);
                        disconnect(mySession);
                    }
                }
            }).setTypeSessioClone(MySession.class)
                    .setDoSomeThingWhenClose(() -> {
                        Logger.error("SERVER CLOSE\n");
                        GameScheduler.shutdown();
        System.exit(0);
                    })
                    .start(PORT);
        } catch (Exception e) {
            Logger.error("Lỗi khi khởi động máy chủ: " + e.getMessage());
        }
    }

    private boolean canConnectWithIp(String ipAddress) {
        Object o = CLIENTS.get(ipAddress);
        if (o == null) {
            CLIENTS.put(ipAddress, 1);
            return true;
        } else {
            int n = Integer.parseInt(String.valueOf(o));
            if (n < Manager.MAX_PER_IP) {
                n++;
                CLIENTS.put(ipAddress, n);
                return true;
            } else {
                return false;
            }
        }
    }

    public void disconnect(MySession session) {
        if (session == null || session.getIP() == null) {
            return;
        }
        Object o = CLIENTS.get(session.getIP());
        if (o != null) {
            int n = Integer.parseInt(String.valueOf(o));
            n--;
            if (n < 0) {
                n = 0;
            }
            CLIENTS.put(session.getIP(), n);
        }
    }

    public void resetNhanQuaHangNgay() {
        List<Player> players = Client.gI().getPlayers();
        int count = 0;
        for (int i = players.size() - 1; i >= 0; i--) {
            Player player = players.get(i);
            if (player != null && player.event != null) {
                player.event.luotNhanNgocMienPhi = 1;
                player.event.luotNhanCapsuleBang = 1;
                player.dailyLimit.lastCheckIn = null;
                count++;
            }
        }
        Logger.success("Đã reset nhận quà hằng ngày cho " + count + " người chơi online.\n");
    }

    public void close() {
        isRunning = false;
        AutoMaintenance.gI().stop();
        ServerNotify.gI().stop();
        LocalAdminApi.gI().stop();
        try {
            ClanService.gI().close();
        } catch (Exception e) {
            Logger.error("Lỗi save clan!\n");
        }
        try {
            ConsignShopManager.gI().save();
        } catch (Exception e) {
            Logger.error("Lỗi save shop ký gửi!\n");
        }
        Client.gI().close();
        Logger.success("SUCCESSFULLY MAINTENANCE!\n");

        try {
            Runtime.getRuntime().exec("cmd /c start restart_server.bat");
        } catch (IOException e) {
            LoggerFactory.getLogger(ServerManager.class).error("Unhandled exception", e);
        }
        System.exit(0);
    }

    private static void activeCommandLine() {
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String line = sc.nextLine();
            switch (line) {
                case "bt":
                    Maintenance.gI().startSeconds(5);
                    break;
                case "bat":
                    AutoMaintenance.AutoMaintenance = true;
                    LoggerFactory.getLogger(ServerManager.class).info("{}", (Object) ("Đã bật chế độ bảo trì tự động."));
                    break;
                case "tat":
                    AutoMaintenance.AutoMaintenance = false;
                    LoggerFactory.getLogger(ServerManager.class).info("{}", (Object) ("Đã tắt chế độ bảo trì tự động."));
                    break;
                case "run":
                try {
                    ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "run.bat");
                    pb.inheritIO();
                    pb.start();
                    LoggerFactory.getLogger(ServerManager.class).info("{}", (Object) ("Đã chạy run.bat"));
                } catch (IOException e) {
                    LoggerFactory.getLogger(ServerManager.class).info("{}", (Object) ("Lỗi khi chạy run.bat: " + e.getMessage()));
                }
                break;
                default:
                    LoggerFactory.getLogger(ServerManager.class).info("{}", (Object) ("Lệnh không hợp lệ."));
                    break;
            }
        }
    }

}
