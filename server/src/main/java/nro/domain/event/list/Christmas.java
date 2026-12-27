package nro.domain.event.list;

import nro.domain.boss.BossID;
import nro.domain.event.Event;

public class Christmas extends Event {

    @Override
    public void boss() {
        createBoss(BossID.ONG_GIA_NOEL, 30);
    }
}
