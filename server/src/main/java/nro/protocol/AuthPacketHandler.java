package nro.protocol;

import nro.app.ServerConfig;
import nro.data.DataRegistry;
import nro.data.model.FlagBag;
import nro.db.AccountRecord;
import nro.db.AccountRepository;
import nro.db.PlayerRepository;
import nro.domain.player.Player;
import nro.domain.world.WorldManager;
import nro.domain.world.Zone;
import nro.network.GameSession;
import nro.network.Message;
import nro.network.PacketDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Xử lý đăng nhập (`-29`), khởi tạo data & tạo nhân vật (`-28`), và yêu cầu tài nguyên (`-67`, `-66`, `-74`, `-63`, `-32`, `11`, `66`).
 */
public final class AuthPacketHandler {

    private static final Logger LOG = LoggerFactory.getLogger(AuthPacketHandler.class);
    private static final Pattern VALID_PLAYER_NAME = Pattern.compile("^[a-zA-Z0-9]{5,15}$");

    private final ServerConfig config;
    private final AccountRepository accountRepo;
    private final PlayerRepository playerRepo;
    private final DataRegistry registry;
    private final WorldManager worldManager;
    private final GameDataPresenter dataPresenter;
    private final MapPresenter mapPresenter;
    private final PlayerAppearancePresenter appearancePresenter;

    public AuthPacketHandler(
            ServerConfig config,
            AccountRepository accountRepo,
            PlayerRepository playerRepo,
            DataRegistry registry,
            WorldManager worldManager,
            GameDataPresenter dataPresenter,
            MapPresenter mapPresenter,
            PlayerAppearancePresenter appearancePresenter) {
        this.config = Objects.requireNonNull(config);
        this.accountRepo = Objects.requireNonNull(accountRepo);
        this.playerRepo = Objects.requireNonNull(playerRepo);
        this.registry = Objects.requireNonNull(registry);
        this.worldManager = Objects.requireNonNull(worldManager);
        this.dataPresenter = Objects.requireNonNull(dataPresenter);
        this.mapPresenter = Objects.requireNonNull(mapPresenter);
        this.appearancePresenter = Objects.requireNonNull(appearancePresenter);
    }

    public void registerAll(PacketDispatcher dispatcher) {
        dispatcher.register(-29, this::handleNotLogin);
        dispatcher.register(-28, this::handleNotMap);
        dispatcher.register(-87, (session, msg) -> dataPresenter.sendUpdateData(session));
        dispatcher.register(-41, this::handleUpdateCaption);
        dispatcher.register(-39, this::handleFinishLoadMap);
        dispatcher.register(-38, this::handleFinishUpdate);
        dispatcher.register(-67, this::handleRequestIcon);
        dispatcher.register(-66, this::handleRequestEffect);
        dispatcher.register(-74, this::handleResource);
        dispatcher.register(-63, this::handleRequestFlagBagImage);
        dispatcher.register(-32, this::handleRequestBgItem);
        dispatcher.register(11, this::handleRequestMobTemplate);
        dispatcher.register(66, this::handleRequestImgByName);
    }

    private void handleNotLogin(GameSession session, Message msg) throws IOException {
        byte sub = msg.reader().readByte();
        switch (sub) {
            case 2 -> handleClientInfo(session, msg);
            case 0 -> handleLogin(session, msg);
            default -> LOG.debug("Unhandled -29 sub={} from session={}", sub, session.id());
        }
    }

    private void handleClientInfo(GameSession session, Message msg) throws IOException {
        msg.reader().readByte(); // clientType
        byte zoom = msg.reader().readByte();
        msg.reader().readBoolean();
        msg.reader().readInt(); // width
        msg.reader().readInt(); // height
        msg.reader().readBoolean(); // qwerty
        msg.reader().readBoolean(); // touch
        String platformVersion = msg.reader().readUTF();

        session.setZoomLevel(zoom);
        session.setClientVersion(platformVersion);
        LOG.debug("Client info session={}: zoom={}, platform={}", session.id(), zoom, platformVersion);
    }

    private void handleLogin(GameSession session, Message msg) throws IOException {
        String username = msg.reader().readUTF();
        String password = msg.reader().readUTF();
        String version = msg.reader().readUTF();
        msg.reader().readByte(); // loginType
        session.setClientVersion(version);

        try {
            AccountRepository.AuthResult auth = accountRepo.authenticate(username, password, false);
            switch (auth.status()) {
                case INVALID_CREDENTIALS -> {
                    mapPresenter.sendServerDialog(session, "Tài khoản hoặc mật khẩu không chính xác.");
                    return;
                }
                case BANNED -> {
                    mapPresenter.sendServerDialog(session, "Tài khoản của bạn đã bị khóa.");
                    return;
                }
                case NOT_ACTIVE -> {
                    mapPresenter.sendServerDialog(session, "Tài khoản chưa được kích hoạt.");
                    return;
                }
                case OK -> {
                    // tiếp tục đăng nhập
                }
            }

            AccountRecord account = auth.account();
            GameSession previous = worldManager.registerAccountSession(account.id(), session);
            if (previous != null && previous != session) {
                LOG.info("Kicking previous session={} for account={} ({})", previous.id(), account.id(), account.username());
                mapPresenter.sendServerDialog(previous, "Tài khoản vừa đăng nhập từ thiết bị khác.");
                previous.disconnect();
            }

            session.setAccount(account.id(), account.username());
            accountRepo.markLoggedIn(account.id(), config.serverId(), session.remoteIp());
            LOG.info("Login OK: user={} (accountId={}, session={})", account.username(), account.id(), session.id());

            dataPresenter.sendDataVersion(session);
            dataPresenter.sendSmallVersion(session);
            dataPresenter.sendBgItemVersion(session);
            dataPresenter.sendDataItemBG(session);
        } catch (SQLException e) {
            LOG.error("Database error during login for user={}", username, e);
            mapPresenter.sendServerDialog(session, "Lỗi hệ thống khi đăng nhập, vui lòng thử lại.");
        }
    }

    private void handleNotMap(GameSession session, Message msg) throws IOException {
        byte sub = msg.reader().readByte();
        switch (sub) {
            case 2 -> handleCreateChar(session, msg);
            case 5 -> dataPresenter.sendUpdateData(session);
            case 6 -> dataPresenter.sendUpdateMap(session);
            case 7 -> dataPresenter.sendUpdateSkill(session);
            case 8 -> dataPresenter.sendUpdateItem(session);
            case 10 -> dataPresenter.sendMapTileTemplate(session, msg.reader().readByte() & 0xFF);
            case 13 -> {
                LOG.info("Client ready (clientOk -28/13): session={}, accountId={}", session.id(), session.accountId());
                if (session.accountId() > 0 && session.player() == null) {
                    enterGameOrCreateChar(session, session.accountId());
                }
            }
            default -> LOG.debug("Unhandled -28 sub={} from session={}", sub, session.id());
        }
    }

    private void handleCreateChar(GameSession session, Message msg) throws IOException {
        if (session.accountId() <= 0) {
            mapPresenter.sendServerDialog(session, "Vui lòng đăng nhập lại.");
            return;
        }
        String name = msg.reader().readUTF().trim();
        int gender = msg.reader().readByte();
        int hair = msg.reader().readByte();

        if (!VALID_PLAYER_NAME.matcher(name).matches()) {
            mapPresenter.sendServerDialog(session, "Tên nhân vật gồm 5-15 ký tự chữ hoặc số, không dấu.");
            return;
        }
        if (gender < 0 || gender > 2) {
            mapPresenter.sendServerDialog(session, "Hành tinh không hợp lệ.");
            return;
        }

        int head = resolveDefaultHead(gender, hair);
        try {
            if (playerRepo.findByAccountId(session.accountId()).isPresent()) {
                enterGameOrCreateChar(session, session.accountId());
                return;
            }
            if (playerRepo.existsByName(name)) {
                mapPresenter.sendServerDialog(session, "Tên nhân vật đã tồn tại.");
                return;
            }
            Player created = playerRepo.createPlayer(session.accountId(), name, gender, head);
            LOG.info("Created player id={} name={} gender={} for account={}",
                    created.id(), created.name(), gender, session.accountId());
            enterWorld(session, created);
        } catch (SQLException e) {
            LOG.error("Database error creating character name={} for account={}", name, session.accountId(), e);
            mapPresenter.sendServerDialog(session, "Không thể tạo nhân vật lúc này.");
        }
    }

    private void enterGameOrCreateChar(GameSession session, int accountId) {
        try {
            Optional<Player> optPlayer = playerRepo.findByAccountId(accountId);
            if (optPlayer.isEmpty()) {
                mapPresenter.sendOpenCreateChar(session);
                return;
            }
            enterWorld(session, optPlayer.get());
        } catch (SQLException e) {
            LOG.error("Failed to load player for account={}", accountId, e);
            mapPresenter.sendServerDialog(session, "Không thể tải dữ liệu nhân vật.");
        }
    }

    private void enterWorld(GameSession session, Player player) {
        session.bindPlayer(player);
        mapPresenter.sendMeLoadAll(session, player);
        mapPresenter.sendMyStats(session, player);
        mapPresenter.sendTaskMain(session, player);
        dataPresenter.sendTileSetInfo(session);
        mapPresenter.sendClearMap(session);

        Optional<Zone> entered = worldManager.enterMap(
                player,
                player.location().mapId(),
                player.location().x(),
                player.location().y()
        );
        if (entered.isEmpty()) {
            mapPresenter.sendServerDialog(session, "Bản đồ hiện không khả dụng.");
            return;
        }
        LOG.info("EnterWorld: player={} (id={}) -> map={} zone={}",
                player.name(), player.id(), entered.get().mapId(), entered.get().zoneId());
        mapPresenter.sendMapInfo(session, player, entered.get());
        if (mapPresenter.currentSubTaskHasPopupNotify(player)) {
            mapPresenter.sendTaskMain(session, player);
        }
    }

    private void handleFinishLoadMap(GameSession session, Message msg) {
        Player player = session.player();
        if (player == null) {
            return;
        }
        LOG.debug("Client finishLoadMap (-39) from player={} (session={})", player.name(), session.id());
        if (mapPresenter.currentSubTaskHasPopupNotify(player)) {
            mapPresenter.sendTaskMain(session, player);
        }
    }

    private void handleUpdateCaption(GameSession session, Message msg) throws IOException {
        byte gender = msg.reader().available() >= 1 ? msg.reader().readByte() : (byte) 0;
        dataPresenter.sendUpdateCaption(session, gender);
    }

    private void handleFinishUpdate(GameSession session, Message msg) throws IOException {
        if (msg.reader().available() >= 4) {
            int targetId = msg.reader().readInt();
            Player self = session.player();
            if (self != null && self.zone() != null) {
                for (Player p : self.zone().playersSnapshot()) {
                    if (p != null && p.id() == targetId) {
                        session.sendMessage(mapPresenter.buildPlayerAddMessage(p));
                        break;
                    }
                }
            }
            return;
        }
        LOG.debug("Client finishUpdate (-38) from session={}", session.id());
    }

    private void handleRequestIcon(GameSession session, Message msg) throws IOException {
        int iconId = msg.reader().readInt();
        dataPresenter.sendIcon(session, iconId);
    }

    private void handleRequestEffect(GameSession session, Message msg) throws IOException {
        int effId = msg.reader().readShort();
        dataPresenter.sendEffectData(session, effId);
    }

    private void handleResource(GameSession session, Message msg) throws IOException {
        byte action = msg.reader().readByte();
        switch (action) {
            case 0 -> dataPresenter.sendImageSourceVersion(session);
            case 1 -> dataPresenter.sendResourceSize(session);
            case 2 -> dataPresenter.sendAllResources(session);
            case 3 -> LOG.debug("Client session={} finished resource sync (-74 action=3)", session.id());
            default -> LOG.debug("Unhandled -74 action={} from session={}", action, session.id());
        }
    }

    private void handleRequestFlagBagImage(GameSession session, Message msg) throws IOException {
        int id = msg.reader().readUnsignedByte();
        FlagBag fb = registry.snapshot().flagBags().get(id);
        if (fb != null) {
            appearancePresenter.sendFlagBagImage(session, fb);
        }
    }

    private void handleRequestBgItem(GameSession session, Message msg) throws IOException {
        int bgId = msg.reader().readShort();
        dataPresenter.sendBgItem(session, bgId);
    }

    private void handleRequestMobTemplate(GameSession session, Message msg) throws IOException {
        int mobId = msg.reader().readUnsignedByte();
        dataPresenter.sendMobTemplateAsset(session, mobId);
    }

    private void handleRequestImgByName(GameSession session, Message msg) throws IOException {
        String name = msg.reader().readUTF();
        dataPresenter.sendImgByName(session, name);
    }

    static int resolveDefaultHead(int gender, int hair) {
        int[] allowed = switch (gender) {
            case 0 -> new int[]{64, 30, 31};
            case 1 -> new int[]{9, 29, 32};
            case 2 -> new int[]{6, 27, 28};
            default -> new int[]{64, 30, 31};
        };
        for (int candidate : allowed) {
            if (candidate == hair) {
                return hair;
            }
        }
        return allowed[0];
    }
}
