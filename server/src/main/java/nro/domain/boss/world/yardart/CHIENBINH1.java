package nro.domain.boss.world.yardart;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.YARDART;

public class CHIENBINH1 extends Yardart {

    public CHIENBINH1() throws Exception {
        super(YARDART, BossID.CHIEN_BINH_1, BossID.CHIEN_BINH);
    }

    @Override
    protected void init() {
        x = 376;
        x2 = 446;
        y = 456;
        y2 = 456;
        range = 1000;
        range2 = 150;
        timeHoiHP = 20000;
        rewardRatio = 3;
    }
}
