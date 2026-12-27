package nro.db.repository.server;

import java.util.List;
import nro.db.SuperRankDAO;
import nro.domain.player.Player;
import nro.domain.pvp.tournament.SuperRankBuilder;

/**
 * Repository for {@code nrobakhi_sv1.super_rank}.
 */
public final class SuperRankRepository {

    private SuperRankRepository() {
    }

    public static List<SuperRankBuilder> getPlayerListInRankRange(int rank, int limit) {
        return SuperRankDAO.getPlayerListInRankRange(rank, limit);
    }

    public static List<SuperRankBuilder> getPlayerListInRank(int rank, int limit) {
        return SuperRankDAO.getPlayerListInRank(rank, limit);
    }

    public static void loadData(Player player) {
        SuperRankDAO.loadData(player);
    }

    public static void updateData(Player player) {
        SuperRankDAO.updateData(player);
    }

    public static void insertData(Player player) {
        SuperRankDAO.insertData(player);
    }

    public static int getRank(int playerId) {
        return SuperRankDAO.getRank(playerId);
    }
}
