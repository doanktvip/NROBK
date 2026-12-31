package nro.domain.boss;

import nro.consts.AppearType;
import nro.consts.ConstPlayer;

/**
 * Minimal runtime-only boss definitions that do not correspond to rows in
 * {@code nrobakhi_common.boss_template}. All regular bosses load 100% from DB
 * via {@link nro.db.repository.common.BossRepository}.
 */
public final class BossesData {

    private BossesData() {
    }

    /**
     * Golden Frieza's summoned skill beams ({@code DeathBeam1..5}, IDs {@code -1051..-1055}).
     */
    public static final BossData DEATH_BEAM = new BossData(
            "$",
            ConstPlayer.XAYDA,
            new short[]{609, 610, 611, -1, -1, -1},
            1000,
            new int[]{500},
            new int[]{6},
            new int[][]{},
            new String[]{},
            new String[]{},
            new String[]{},
            AppearType.CALL_BY_ANOTHER
    );
}
