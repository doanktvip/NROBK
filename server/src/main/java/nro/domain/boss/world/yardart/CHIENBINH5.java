package nro.domain.boss.world.yardart;


import nro.domain.boss.BossID;
import static nro.domain.boss.BossType.YARDART;

public class CHIENBINH5 extends Yardart {

    public CHIENBINH5() throws Exception {
        super(YARDART, BossID.CHIEN_BINH_5, BossID.CHIEN_BINH);
    }

    @Override
    protected void init() {
        x = 1199;
        x2 = 1269;
        y = 456;
        y2 = 432;
        range = 1000;
        range2 = 150;
        timeHoiHP = 20000;
        rewardRatio = 3;
    }

}
