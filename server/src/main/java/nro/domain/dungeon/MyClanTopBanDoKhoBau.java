package nro.domain.dungeon;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import nro.domain.player.Player;

/**
 * @author By Mr Blue
 */
public class MyClanTopBanDoKhoBau {

    @Getter
    private List<Player> list = new ArrayList<>();
    private long lastLoadedTime = 0;

    private static final MyClanTopBanDoKhoBau INSTANCE = new MyClanTopBanDoKhoBau();

    public static MyClanTopBanDoKhoBau getInstance() {
        return INSTANCE;
    }

    public void load2(int idLeader) {
        list.clear();
        long now = System.currentTimeMillis();
        if (now - lastLoadedTime < 5000) {
            return;
        }
        lastLoadedTime = now;
        // Legacy column `player.thanhTichBang` removed in nrobakhi_sv1; dungeon leaderboard moved to `clan.dungeon_data`.
    }
}
