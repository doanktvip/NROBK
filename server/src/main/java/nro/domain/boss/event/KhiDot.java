package nro.domain.boss.event;


import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.EVENT_TRUNGTHU;
import nro.domain.world.map.ItemMap;
import nro.domain.player.Player;
import nro.domain.common.Service;
import nro.utils.Util;

public class KhiDot extends Boss {

    public KhiDot() throws Exception {
        super(EVENT_TRUNGTHU, BossID.KHIDOT, true, true);
    }

    @Override
    public void reward(Player plKill) {
        ItemMap it = new ItemMap(this.zone, 1045, 1, this.location.x, this.zone.map.yPhysicInTop(this.location.x,
                this.location.y - 24), plKill.id);
        Service.gI().dropItemMap(this.zone, it);
    }

    @Override
    public void joinMap() {
        super.joinMap(); //To change body of generated methods, choose Tools | Templates.
        st = System.currentTimeMillis();
    }

    private long st;

    @Override
    public void autoLeaveMap() {
        if (Util.canDoWithTime(st, 900000)) {
            this.leaveMapNew();
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
        }
    }
}
