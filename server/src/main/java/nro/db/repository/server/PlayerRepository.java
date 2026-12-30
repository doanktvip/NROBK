package nro.db.repository.server;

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
            "UPDATE player SET data_activities = JSON_SET(COALESCE(data_activities, '{}'), '$.luyenTap', CAST(? AS JSON)) WHERE id = ?";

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
            String luyenTapJson = PlayerSaver.serializeTraining(player.traning, player.isOffline).toString();
            LocalManager.executeServerUpdate(UPDATE_PLAYER_TRAINING, luyenTapJson, player.id);
        } catch (Exception e) {
            Logger.logException(PlayerRepository.class, e, "Error updating data_activities.luyenTap");
        }
    }
}
