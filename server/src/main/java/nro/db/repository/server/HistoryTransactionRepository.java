package nro.db.repository.server;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import nro.db.LocalManager;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.utils.Logger;
import nro.utils.TimeUtil;

/**
 * Repository for {@code nrobakhi_sv1.history_transaction}.
 */
public final class HistoryTransactionRepository {

    private static final String INSERT_HISTORY =
            "INSERT INTO history_transaction (player_1, player_2, item_player_1, item_player_2, "
            + "bag_1_before_tran, bag_2_before_tran, bag_1_after_tran, bag_2_after_tran, time_tran) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String DELETE_OLD_HISTORY =
            "DELETE FROM history_transaction WHERE time_tran < ?";

    private HistoryTransactionRepository() {
    }

    public static void insert(Player pl1, Player pl2, int goldP1, int goldP2,
                              List<Item> itemP1, List<Item> itemP2,
                              List<Item> bag1Before, List<Item> bag2Before,
                              List<Item> bag1After, List<Item> bag2After,
                              long gold1Before, long gold2Before,
                              long gold1After, long gold2After) {
        String player1 = pl1.name + " (" + pl1.id + ")";
        String player2 = pl2.name + " (" + pl2.id + ")";
        StringBuilder itemPlayer1 = new StringBuilder("Gold: ").append(goldP1).append(", ");
        StringBuilder itemPlayer2 = new StringBuilder("Gold: ").append(goldP2).append(", ");

        List<Item> doGD1 = aggregateTradeItems(itemP1);
        List<Item> doGD2 = aggregateTradeItems(itemP2);

        for (Item item : doGD1) {
            if (item.isNotNullItem()) {
                itemPlayer1.append(item.template.name).append(" (x").append(item.quantityGD).append("),");
            }
        }
        for (Item item : doGD2) {
            if (item.isNotNullItem()) {
                itemPlayer2.append(item.template.name).append(" (x").append(item.quantityGD).append("),");
            }
        }

        String beforeTran1 = formatBag(bag1Before);
        String beforeTran2 = formatBag(bag2Before);
        String afterTran1 = formatBag(bag1After);
        String afterTran2 = formatBag(bag2After);

        try {
            LocalManager.executeServerUpdate(INSERT_HISTORY,
                    player1, player2, itemPlayer1.toString(), itemPlayer2.toString(),
                    beforeTran1, beforeTran2, afterTran1, afterTran2,
                    new Timestamp(System.currentTimeMillis()));
        } catch (Exception ex) {
            Logger.logException(HistoryTransactionRepository.class, ex, "Error inserting history_transaction");
        }
    }

    public static void deleteHistory() {
        String cutoff = TimeUtil.getTimeBeforeCurrent(3 * 24 * 60 * 60 * 1000, "yyyy-MM-dd");
        try (Connection con = LocalManager.getServerConnection();
             PreparedStatement ps = con.prepareStatement(DELETE_OLD_HISTORY)) {
            ps.setString(1, cutoff);
            ps.executeUpdate();
        } catch (Exception ex) {
            Logger.logException(HistoryTransactionRepository.class, ex, "Error deleting old history_transaction");
        }
    }

    private static List<Item> aggregateTradeItems(List<Item> items) {
        List<Item> result = new ArrayList<>();
        for (Item item : items) {
            if (!item.isNotNullItem()) {
                continue;
            }
            Item existing = null;
            for (Item candidate : result) {
                if (candidate.template.id == item.template.id) {
                    existing = candidate;
                    break;
                }
            }
            if (existing == null) {
                result.add(item);
            } else {
                existing.quantityGD += item.quantityGD;
            }
        }
        return result;
    }

    private static String formatBag(List<Item> bag) {
        StringBuilder sb = new StringBuilder();
        for (Item item : bag) {
            if (item.isNotNullItem()) {
                sb.append(item.template.name).append(" (x").append(item.quantity).append("),");
            }
        }
        return sb.toString();
    }
}
