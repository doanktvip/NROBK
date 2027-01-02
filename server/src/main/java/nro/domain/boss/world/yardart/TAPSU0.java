package nro.domain.boss.world.yardart;

import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.YARDART;

public class TAPSU0 extends Yardart {

    public TAPSU0() throws Exception {
        super(YARDART, BossID.TAP_SU_0, BossID.TAP_SU);
    }

    @Override
    protected void init() {
        x = 170;
        x2 = 240;
        y = 456;
        y2 = 456;
        range = 1000;
        range2 = 150;
        timeHoiHP = 30000;
        rewardRatio = 5;
    }
}
