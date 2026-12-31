package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.DHVT;
import nro.domain.player.Player;

public class SoiHecQuyn extends The23rdMartialArtCongress {

    public SoiHecQuyn(Player player) throws Exception {
        super(DHVT, BossID.SOI_HEC_QUYN);
        this.playerAtt = player;
    }
}
