package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.DHVT;
import nro.domain.player.Player;

public class Pocolo extends The23rdMartialArtCongress {

    public Pocolo(Player player) throws Exception {
        super(DHVT, BossID.PO_CO_LO, BossID.POCOLO);
        this.playerAtt = player;
    }
}
