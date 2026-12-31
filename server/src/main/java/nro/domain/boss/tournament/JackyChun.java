package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.DHVT;
import nro.domain.player.Player;

public class JackyChun extends The23rdMartialArtCongress {

    public JackyChun(Player player) throws Exception {
        super(DHVT, BossID.JACKY_CHUN);
        this.playerAtt = player;
    }
}
