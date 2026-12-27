package nro.app;

import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.db.AccountRepository;
import nro.db.DatabaseManager;
import nro.db.PlayerRepository;
import nro.domain.player.Player;
import nro.domain.task.TaskEngine;
import nro.domain.world.WorldManager;
import nro.domain.world.Zone;
import nro.network.GameSession;
import nro.network.KeyHandler;
import nro.network.NetworkServer;
import nro.network.PacketDispatcher;
import nro.network.SessionManager;
import nro.protocol.AuthPacketHandler;
import nro.protocol.EffectPresenter;
import nro.protocol.GameDataPresenter;
import nro.protocol.ItemDataPresenter;
import nro.protocol.MapPresenter;
import nro.protocol.MovementPacketHandler;
import nro.protocol.NpcPacketHandler;
import nro.protocol.NpcPresenter;
import nro.protocol.PlayerAppearancePresenter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.CountDownLatch;

/**
 * Điểm khởi chạy chính của NgocRongBaKhi Java 21 Server.
 */
public final class ServerMain {

    private static final Logger LOG = LoggerFactory.getLogger(ServerMain.class);

    private ServerMain() {
    }

    public static void main(String[] args) {
        long startMs = System.currentTimeMillis();
        Path configPath = Path.of("Config.properties");
        boolean dryRun = false;

        for (String arg : args) {
            if ("--dry-run".equalsIgnoreCase(arg)) {
                dryRun = true;
            } else if (arg.startsWith("--config=")) {
                configPath = Path.of(arg.substring("--config=".length()));
            }
        }

        try {
            ServerConfig config = ServerConfig.load(configPath);
            LOG.info("=== {} (SV {}) | public={}:{} | maxPlayer={} ===",
                    config.serverName(), config.serverId(), config.serverIp(), config.serverPort(), config.maxPlayer());

            DatabaseManager db = new DatabaseManager(config);
            DataRegistry registry = new DataRegistry(db);
            DataSnapshot snapshot = registry.loadAll();

            if (dryRun) {
                LOG.info("Dry-run READY in {} ms, shutting down.", System.currentTimeMillis() - startMs);
                db.close();
                return;
            }

            AccountRepository accountRepo = new AccountRepository(db);
            PlayerRepository playerRepo = new PlayerRepository(db);
            WorldManager worldManager = new WorldManager(snapshot);

            ItemDataPresenter itemDataPresenter = new ItemDataPresenter(registry);
            GameDataPresenter dataPresenter = new GameDataPresenter(registry, itemDataPresenter, Path.of(config.dataDir()));
            MapPresenter mapPresenter = new MapPresenter(registry);
            NpcPresenter npcPresenter = new NpcPresenter(registry);
            PlayerAppearancePresenter appearancePresenter = new PlayerAppearancePresenter();
            EffectPresenter effectPresenter = new EffectPresenter();

            TaskEngine taskEngine = new TaskEngine(registry, mapPresenter, p -> {
                try {
                    playerRepo.savePlayer(p);
                } catch (SQLException e) {
                    LOG.warn("Failed to save task progress for player={}", p.id(), e);
                }
            });

            PacketDispatcher dispatcher = new PacketDispatcher();
            new AuthPacketHandler(
                    config, accountRepo, playerRepo, registry, worldManager,
                    dataPresenter, mapPresenter, appearancePresenter
            ).registerAll(dispatcher);
            new MovementPacketHandler(worldManager, mapPresenter, taskEngine).registerAll(dispatcher);
            new NpcPacketHandler(registry, taskEngine, npcPresenter).registerAll(dispatcher);

            LOG.debug("Presenters ready: appearance={}, effects={}",
                    appearancePresenter.getClass().getSimpleName(),
                    effectPresenter.getClass().getSimpleName());

            SessionManager sessionManager = new SessionManager(config.maxPerIp(), config.maxPlayer());
            KeyHandler keyHandler = new KeyHandler("", 0, false, dataPresenter::sendImageSourceVersion);
            NetworkServer networkServer = new NetworkServer(
                    config.bindHost(),
                    config.serverPort(),
                    sessionManager,
                    keyHandler,
                    dispatcher,
                    session -> handleDisconnect(session, worldManager, mapPresenter, playerRepo, accountRepo)
            );

            CountDownLatch shutdownLatch = new CountDownLatch(1);
            Runtime.getRuntime().addShutdownHook(Thread.ofPlatform().name("server-shutdown").unstarted(() -> {
                LOG.info("Shutdown signal received, stopping server...");
                networkServer.stop();
                db.close();
                shutdownLatch.countDown();
            }));

            networkServer.start();
            LOG.info("Server READY in {} ms (bind={}:{}, handlers={})",
                    System.currentTimeMillis() - startMs, config.bindHost(), networkServer.boundPort(), dispatcher.handlerCount());
            shutdownLatch.await();
        } catch (Exception e) {
            LOG.error("Fatal error during server startup", e);
            System.exit(1);
        }
    }

    private static void handleDisconnect(
            GameSession session,
            WorldManager worldManager,
            MapPresenter mapPresenter,
            PlayerRepository playerRepo,
            AccountRepository accountRepo) {
        if (session == null) {
            return;
        }
        Player player = session.player();
        if (player != null) {
            Zone oldZone = worldManager.removePlayerFromWorld(player);
            if (oldZone != null) {
                oldZone.broadcast(() -> mapPresenter.buildPlayerRemoveMessage(player.id()), player.id());
            }
            try {
                playerRepo.savePlayer(player);
            } catch (SQLException e) {
                LOG.error("Failed to save player id={} on disconnect", player.id(), e);
            }
            session.unbindPlayer();
        }

        int accountId = session.accountId();
        if (accountId > 0) {
            worldManager.unregisterAccountSession(accountId, session);
            try {
                accountRepo.markLoggedOut(accountId);
            } catch (SQLException e) {
                LOG.error("Failed to mark account id={} logged out", accountId, e);
            }
        }
    }
}
