package nro.domain.boss.tournament;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.DHVT;
import nro.domain.player.Player;

public class TauPayPay extends The23rdMartialArtCongress {

    public TauPayPay(Player player) throws Exception {
        super(DHVT, BossID.TAU_PAY_PAY, BossID.TAUPAYPAY);
        this.playerAtt = player;
    }
}
