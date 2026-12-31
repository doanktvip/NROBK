package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.consts.BossType.PHOBAN;
import nro.domain.player.Player;

public class Yamcha extends The23rdMartialArtCongress {

    public Yamcha(Player player) throws Exception {
        super(PHOBAN, BossID.YAMCHA);
        this.playerAtt = player;
    }
}
