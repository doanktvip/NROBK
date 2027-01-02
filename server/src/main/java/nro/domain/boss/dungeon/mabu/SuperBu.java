package nro.domain.boss.dungeon.mabu;


import org.slf4j.LoggerFactory;
import nro.domain.boss.Boss;
import nro.domain.boss.manager.BossBucketType;
import nro.domain.boss.manager.BossRegistry;
import nro.domain.boss.BossID;
import nro.domain.boss.BossStatus;
import static nro.domain.boss.BossType.MABU_2H;
import java.util.ArrayList;
import java.util.List;
import nro.domain.player.Player;
import nro.domain.skill.EffectSkillService;
import nro.domain.common.Service;
import nro.utils.Util;
import nro.app.ServerNotify;
import nro.domain.skill.SkillService;
import nro.domain.task.TaskService;
import nro.domain.world.map.ChangeMapService;
import nro.utils.SkillUtil;

public class SuperBu extends Boss {

    public SuperBu() throws Exception {
        super(MABU_2H, BossID.SUPERBU);
    }

    @Override
    public void joinMap() {
        if (zoneFinal != null) {
            this.zone = zoneFinal;
        }
        ChangeMapService.gI().changeMap(this, this.zone, -1, -1);
        this.changeStatus(BossStatus.ACTIVE);
    }

    @Override
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100)) {
            this.lastTimeAttack = System.currentTimeMillis();
            try {
                Player pl = getPlayerAttack();
                if (pl == null || pl.isDie()) {
                    return;
                }
                this.playerSkill.skillSelect = selectReadySkill();
                if (this.playerSkill.skillSelect == null) {
                    return;
                }
                if (Util.getDistance(this, pl) <= this.getRangeCanAttackWithSkillSelect()) {
                    if (Util.isTrue(5, 20)) {
                        if (SkillUtil.isUseSkillChuong(this)) {
                            this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(20, 200)), pl.location.y);
                        } else {
                            this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(10, 40)), pl.location.y);
                        }
                    }
                    SkillService.gI().useSkill(this, pl, null, -1, null);
                    checkPlayerDie(pl);
                } else {
                    if (Util.isTrue(1, 2)) {
                        this.moveToPlayer(pl);
                    }
                }
            } catch (Exception ex) {
                LoggerFactory.getLogger(SuperBu.class).error("Unhandled exception in SuperBu.attack", ex);
            }
        }
    }

    @Override
    public void reward(Player plKill) {
        int diem = 5;
        plKill.event.addEventPoint(diem);
        Service.gI().sendThongBao(plKill, "+5 Point");
        TaskService.gI().checkDoneTaskKillBoss(plKill, this);
    }

    @Override
    public synchronized long injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.zone != null) {
            Boss boss = BossRegistry.gI().bucket(BossBucketType.FINAL_BOSS).getBossById(BossID.MABU, 127, this.zone.zoneId);
            if (boss != null) {
                boss.injured(plAtt, damage, piercing, isMobAttack);
            }
        }
        return super.injured(plAtt, damage, piercing, isMobAttack);
    }

    @Override
    public void die(Player plKill) {
        if (plKill != null) {
            List<Player> pls = new ArrayList<>();
            Boss boss = BossRegistry.gI().bucket(BossBucketType.FINAL_BOSS).getBossById(BossID.MABU, 127, this.zone.zoneId);
            if (boss != null) {
                List<Player> players = ((Mabu2H) boss).maBuEat;
                for (Player pl : players) {
                    pls.add(pl);
                }
                for (Player pl : pls) {
                    if (pl.zone != null && pl.zone.map.mapId == 128) {
                        ChangeMapService.gI().changeMap(pl, 127, this.zone.zoneId, -1, 312);
                    }
                }
                players.clear();
            }
            handleBossRewards(plKill);
            ServerNotify.gI().notify(plKill.name + ": Đã tiêu diệt được " + this.name + " mọi người đều ngưỡng mộ.");
        }
        this.changeStatus(BossStatus.DIE);
    }

}
