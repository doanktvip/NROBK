package nro.domain.boss.mini;

import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.boss.BossID;
import nro.db.repository.common.BossRepository;
import nro.domain.boss.BossStatus;
import nro.consts.ConstPlayer;
import java.util.Random;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import nro.domain.player.Player;
import nro.domain.player.PlayerService;
import nro.domain.common.Service;
import nro.domain.skill.SkillService;
import nro.domain.task.TaskService;
import nro.domain.skill.Skill;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */
public class RongNhi extends Boss {

    private long st;

    public RongNhi() throws Exception {
        super(BossID.RONG_NHI, true, true, BossRepository.requireBossData(BossID.RONG_NHI_1));
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
    }

    @Override
    public void reward(Player plKill) {
        if (Util.isTrue(20, 100)) {
            int[] items = Util.isTrue(20, 100) ? new int[]{1821} : new int[]{18, 19, 20};
            int randomItem = items[new Random().nextInt(items.length)];
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, randomItem, 1,
                    this.location.x, this.zone.map.yPhysicInTop(this.location.x, this.location.y - 24), plKill.id));
            int diem = 5;
            plKill.event.addEventPoint(diem);
            Service.gI().sendThongBao(plKill, "+5 Point");
        }
    }

    @Override
    public void autoLeaveMap() {
        if (Util.canDoWithTime(st, 900000)) {
            this.changeStatus(BossStatus.LEAVE_MAP);
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
        }
    }
}
