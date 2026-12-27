package nro.db.repository.server;

import nro.db.MrBlue;
import nro.db.PlayerDAO;
import nro.domain.player.Player;
import nro.domain.player.system.AntiLogin;
import nro.network.MySession;

/**
 * Repository for {@code nrobakhi_sv1.player}.
 */
public final class PlayerRepository {

    private PlayerRepository() {
    }

    public static Player login(MySession session, AntiLogin antiLogin) {
        return MrBlue.login(session, antiLogin);
    }

    public static void updatePlayer(Player player) {
        PlayerDAO.updatePlayer(player);
    }

    public static boolean createNewPlayer(int userId, String name, byte gender, int hair) {
        return PlayerDAO.createNewPlayer(userId, name, gender, hair);
    }

    public static Player loadById(long id) {
        return MrBlue.loadById(id);
    }
}
