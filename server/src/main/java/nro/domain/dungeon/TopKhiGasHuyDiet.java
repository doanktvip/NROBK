package nro.domain.dungeon;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import nro.domain.player.Player;

/**
 * @author By Mr Blue
 */
public class TopKhiGasHuyDiet {

    @Getter
    private List<Player> list = new ArrayList<>();
    private static final TopKhiGasHuyDiet INSTANCE = new TopKhiGasHuyDiet();

    public static TopKhiGasHuyDiet getInstance() {
        return INSTANCE;
    }

    public void load() {
        list.clear();
        // Legacy column `player.thanhTichKhiGas` removed in nrobakhi_sv1; dungeon leaderboard moved to `clan.dungeon_data`.
    }
}
