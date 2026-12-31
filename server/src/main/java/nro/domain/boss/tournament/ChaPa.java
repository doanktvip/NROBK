package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.DHVT;
import nro.domain.player.Player;

public class ChaPa extends The23rdMartialArtCongress {

    public ChaPa(Player player) throws Exception {
        super(DHVT, BossID.CHA_PA);
        this.playerAtt = player;
    }
}
