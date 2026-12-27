package nro.domain.event.list;


import nro.domain.boss.BossID;
import nro.domain.event.Event;

public class HungVuong extends Event {

    @Override
    public void boss() {
        createBoss(BossID.THUY_TINH, 10);
    }
}
