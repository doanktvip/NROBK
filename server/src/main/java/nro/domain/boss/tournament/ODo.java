package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.consts.BossType.PHOBAN;
import nro.domain.player.Player;

public class ODo extends The23rdMartialArtCongress {

    public ODo(Player player) throws Exception {
        super(PHOBAN, BossID.O_DO);
        this.playerAtt = player;
    }
}
