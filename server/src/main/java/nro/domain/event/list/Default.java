package nro.domain.event.list;


import nro.domain.boss.BossID;
import nro.domain.event.Event;

public class Default extends Event {

    @Override
    public void boss() {
        createBoss(BossID.BROLY, 30);
    }

}
