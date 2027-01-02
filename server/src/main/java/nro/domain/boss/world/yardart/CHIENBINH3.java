package nro.domain.boss.world.yardart;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.YARDART;

public class CHIENBINH3 extends Yardart {

    public CHIENBINH3() throws Exception {
        super(YARDART, BossID.CHIEN_BINH_3, BossID.CHIEN_BINH);
    }

    @Override
    protected void init() {
        x = 787;
        x2 = 857;
        y = 456;
        y2 = 456;
        range = 1000;
        range2 = 150;
        timeHoiHP = 20000;
        rewardRatio = 3;
    }

}
