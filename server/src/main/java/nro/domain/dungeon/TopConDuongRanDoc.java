package nro.domain.dungeon;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import nro.domain.player.Player;

/**
 * @author By Mr Blue
 */
public class TopConDuongRanDoc {

    @Getter
    private List<Player> list = new ArrayList<>();
    private static final TopConDuongRanDoc INSTANCE = new TopConDuongRanDoc();

    public static TopConDuongRanDoc getInstance() {
        return INSTANCE;
    }

    public void load() {
        list.clear();
        // Legacy column `player.thanhTichCDRD` removed in nrobakhi_sv1; dungeon leaderboard moved to `clan.dungeon_data`.
    }
}
