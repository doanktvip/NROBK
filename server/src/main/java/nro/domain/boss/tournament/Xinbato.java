package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.DHVT;
import nro.domain.player.Player;

public class Xinbato extends The23rdMartialArtCongress {

    public Xinbato(Player player) throws Exception {
        super(DHVT, BossID.XINBATO);
        this.playerAtt = player;
    }
}
