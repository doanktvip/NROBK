package nro.domain.boss.tournament;



import org.slf4j.LoggerFactory;
import nro.domain.boss.BossID;
import nro.domain.boss.BossesData;
import static nro.consts.BossType.PHOBAN;
import nro.domain.player.Player;
import nro.domain.skill.EffectSkillService;
import nro.utils.Util;

public class ThienXinHang extends The23rdMartialArtCongress {

    private long lastTimePhanThan = System.currentTimeMillis();

    public ThienXinHang(Player player) throws Exception {
        super(PHOBAN, BossID.THIEN_XIN_HANG, BossesData.THIEN_XIN_HANG);
        this.playerAtt = player;
    }

    @Override
    public void attack() {
        try {
            EffectSkillService.gI().removeStun(this);
            if (Util.canDoWithTime(lastTimePhanThan, 30000)) {
                lastTimePhanThan = System.currentTimeMillis();
                phanThan();
            }
        } catch (Exception ex) {
            LoggerFactory.getLogger(ThienXinHang.class).error("Unhandled exception", ex);
        }
        super.attack();
    }

    private void phanThan() {
        try {
            new ThienXinHangClone(BossID.THIEN_XIN_HANG_CLONE, playerAtt);
            new ThienXinHangClone(BossID.THIEN_XIN_HANG_CLONE1, playerAtt);
            new ThienXinHangClone(BossID.THIEN_XIN_HANG_CLONE2, playerAtt);
            new ThienXinHangClone(BossID.THIEN_XIN_HANG_CLONE3, playerAtt);
        } catch (Exception e) {
            LoggerFactory.getLogger(ThienXinHang.class).error("Unhandled exception", e);
        }
    }
}
