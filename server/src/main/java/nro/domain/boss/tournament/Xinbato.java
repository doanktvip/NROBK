package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import nro.domain.boss.BossesData;
import static nro.consts.BossType.PHOBAN;
import nro.domain.player.Player;

public class Xinbato extends The23rdMartialArtCongress {

    public Xinbato(Player player) throws Exception {
        super(PHOBAN, BossID.XINBATO, BossesData.XINBATO);
        this.playerAtt = player;
    }
}
