package nro.domain.boss.mini;

import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import nro.domain.boss.BossStatus;
import nro.domain.boss.manager.BossManager;
import nro.domain.world.map.Zone;

import static nro.domain.boss.BossType.MINI;

public class TaoPaiPai extends Boss {

    public TaoPaiPai() throws Exception {
        super(MINI, BossID.TAU_PAY_PAY_DONG_NAM_KARIN);
    }

    @Override
    public Zone getMapJoin() {
        if (this.zoneFinal != null) {
            if (this.zoneFinal.isDisposed() || !this.zoneFinal.hasAnyRealPlayer()) {
                return null;
            }
            return this.zoneFinal;
        }
        return super.getMapJoin();
    }

    @Override
    public void respawn() {
        if (this.zoneFinal != null && (this.zoneFinal.isDisposed() || !this.zoneFinal.hasAnyRealPlayer())) {
            this.leaveMap();
            BossManager.gI().removeBoss(this);
            return;
        }
        super.respawn();
    }

    @Override
    public void joinMap() {
        if (this.zoneFinal != null) {
            if (this.zoneFinal.isDisposed() || !this.zoneFinal.hasAnyRealPlayer()) {
                this.leaveMap();
                BossManager.gI().removeBoss(this);
                return;
            }
            this.joinMapByZone(this.zoneFinal);
            this.changeStatus(BossStatus.CHAT_S);
            return;
        }
        super.joinMap();
    }
}
