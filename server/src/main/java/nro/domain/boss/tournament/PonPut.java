package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.consts.BossType.PHOBAN;
import nro.domain.player.Player;

public class PonPut extends The23rdMartialArtCongress {

    public PonPut(Player player) throws Exception {
        super(PHOBAN, BossID.PON_PUT);
        this.playerAtt = player;
    }
}
