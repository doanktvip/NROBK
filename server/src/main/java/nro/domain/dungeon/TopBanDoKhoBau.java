package nro.domain.dungeon;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import nro.domain.player.Player;

/**
 * @author By Mr Blue
 */
public class TopBanDoKhoBau {

    @Getter
    private List<Player> list = new ArrayList<>();
    private static final TopBanDoKhoBau INSTANCE = new TopBanDoKhoBau();

    public static TopBanDoKhoBau getInstance() {
        return INSTANCE;
    }

    public void load() {
        list.clear();
        // Legacy column `player.thanhTichBang` removed in nrobakhi_sv1; dungeon leaderboard moved to `clan.dungeon_data`.
    }
}
