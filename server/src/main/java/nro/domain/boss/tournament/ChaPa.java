package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import nro.domain.boss.BossesData;
import static nro.consts.BossType.PHOBAN;
import nro.domain.player.Player;

public class ChaPa extends The23rdMartialArtCongress {

    public ChaPa(Player player) throws Exception {
        super(PHOBAN, BossID.CHA_PA, BossesData.CHA_PA);
        this.playerAtt = player;
    }
}
