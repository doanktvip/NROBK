package nro.db.repository.server;

import java.sql.Timestamp;
import java.util.List;
import nro.db.HistoryTransactionDAO;
import nro.domain.item.Item;
import nro.domain.player.Player;

/**
 * Repository for {@code nrobakhi_sv1.history_transaction}.
 */
public final class HistoryTransactionRepository {

    private HistoryTransactionRepository() {
    }

    public static void insert(Player pl1, Player pl2, int goldP1, int goldP2,
                              List<Item> itemP1, List<Item> itemP2,
                              List<Item> bag1Before, List<Item> bag2Before,
                              List<Item> bag1After, List<Item> bag2After,
                              long gold1Before, long gold2Before,
                              long gold1After, long gold2After) {
        HistoryTransactionDAO.insert(pl1, pl2, goldP1, goldP2, itemP1, itemP2,
                bag1Before, bag2Before, bag1After, bag2After,
                gold1Before, gold2Before, gold1After, gold2After);
    }

    public static void deleteHistory() {
        HistoryTransactionDAO.deleteHistory();
    }
}
