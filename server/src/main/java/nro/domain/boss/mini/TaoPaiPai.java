package nro.domain.boss.mini;

import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import nro.domain.common.Service;
import nro.domain.player.Player;

import static nro.domain.boss.BossType.MINI;

public class TaoPaiPai extends Boss {

    public TaoPaiPai() throws Exception {
        super(MINI, BossID.TAU_PAY_PAY_DONG_NAM_KARIN);
    }

    @Override
    public synchronized long injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        long rawDamage = damage;
        long actualDamage = super.injured(plAtt, damage, piercing, isMobAttack);
        if (actualDamage > 0 && rawDamage > 0 && plAtt != null && !plAtt.isBoss && plAtt.nPoint != null) {
            long baseTnsm = Math.max(1L, rawDamage + (long) (this.nPoint.hpMax * 0.0005));
            long tnsm = plAtt.nPoint.calSucManhTiemNang(baseTnsm, true);
            if (tnsm > 0) {
                Service.gI().addSMTN(plAtt, (byte) 2, tnsm, true);
            }
        }
        return actualDamage;
    }
}
