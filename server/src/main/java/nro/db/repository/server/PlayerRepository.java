package nro.db.repository.server;

import com.google.gson.JsonArray;
import java.sql.Connection;
import java.sql.PreparedStatement;
import nro.db.LocalManager;
import nro.db.LocalResultSet;
import nro.db.codec.PlayerLoader;
import nro.db.codec.PlayerSaver;
import nro.db.pool.ServerDataSource;
import nro.domain.player.Player;
import nro.domain.player.system.AntiLogin;
import nro.network.MySession;
import nro.utils.Logger;

/**
 * Repository for {@code nrobakhi_sv1.player}.
 */
public final class PlayerRepository {

    private static final String SELECT_PLAYER_ID_BY_NAME =
            "SELECT id FROM player WHERE name = ? LIMIT 1";

    private static final String UPDATE_PLAYER_NAME =
            "UPDATE player SET name = ? WHERE id = ?";

    private static final String CLEAR_PLAYER_CLAN =
            "UPDATE player SET clan_id = -1 WHERE id = ?";

    private static final String UPDATE_PLAYER_TRAINING =
            "UPDATE player SET data_luyentap = ? WHERE id = ?";

    private PlayerRepository() {
    }

    public static Player login(MySession session, String password, AntiLogin antiLogin) {
        return PlayerLoader.login(session, password, antiLogin);
    }

    public static Player loginAuthenticated(MySession session) {
        return PlayerLoader.loginAuthenticated(session);
    }

    public static Player loadById(long id) {
        return PlayerLoader.loadById(id);
    }

    public static boolean createNewPlayer(int userId, String name, byte gender, int hair) {
        return PlayerSaver.createNewPlayer(userId, name, gender, hair);
    }

    public static void updatePlayer(Player player) {
        PlayerSaver.updatePlayer(player);
    }

    public static boolean checkLogout(Player player) {
        try (Connection con = ServerDataSource.getConnection()) {
            return PlayerSaver.checkLogout(con, player);
        } catch (Exception e) {
            Logger.logException(PlayerRepository.class, e, "Error checking player logout");
            return false;
        }
    }

    public static boolean subVnd(Player player, int num) {
        return PlayerSaver.subvnd(player, num);
    }

    public static boolean existsByName(String name) throws Exception {
        LocalResultSet rs = LocalManager.executeServerQuery(SELECT_PLAYER_ID_BY_NAME, name);
        return rs.next();
    }

    public static void updateName(long playerId, String newName) throws Exception {
        LocalManager.executeServerUpdate(UPDATE_PLAYER_NAME, newName, playerId);
    }

    public static void clearClanId(int playerId) {
        try (Connection con = ServerDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(CLEAR_PLAYER_CLAN)) {
            ps.setInt(1, playerId);
            ps.executeUpdate();
        } catch (Exception ex) {
            Logger.logException(PlayerRepository.class, ex, "Lỗi clearClanId id=" + playerId);
        }
    }

    public static void updateTraining(Player player) {
        if (player == null || !player.idMark.isLoadedAllDataPlayer()) {
            return;
        }
        try {
            JsonArray arr = new JsonArray();
            arr.add(player.traning.levelLuyenTap);
            arr.add(player.traning.dangKyTapTuDong);
            arr.add(player.traning.mapIdDangTapTuDong);
            arr.add(player.traning.tnsmLuyenTap);
            arr.add(player.isOffline ? player.traning.lastTimeOffline : System.currentTimeMillis());
            arr.add(player.traning.getTop());
            arr.add(player.traning.getTime());
            arr.add(player.traning.getLastTime());
            arr.add(player.traning.getLastTop());
            arr.add(player.traning.getLastRewardTime());
            LocalManager.executeServerUpdate(UPDATE_PLAYER_TRAINING, arr.toString(), player.id);
        } catch (Exception e) {
            Logger.logException(PlayerRepository.class, e, "Error updating data_luyentap");
        }
    }
}
