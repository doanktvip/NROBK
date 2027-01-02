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
import nro.domain.item.ItemTimeService;
import nro.domain.skill.SkillService;
import nro.domain.task.TaskService;
import nro.domain.world.map.ChangeMapService;
import nro.domain.skill.Skill;
import nro.utils.SkillUtil;

public class Mabu2H extends Boss {

    private long lastTimePetrify;
    public List<Player> maBuEat = new ArrayList<>();

    public Mabu2H() throws Exception {
        super(MABU_2H, BossID.MABU);
    }

    @Override
    public void joinMap() {
        if (zoneFinal != null) {
            this.zone = zoneFinal;
        }
        ChangeMapService.gI().changeMap(this, this.zone, this.location.x, this.location.y);
        this.changeStatus(BossStatus.ACTIVE);
    }

    private void petrifyPlayersInTheMap() {
        for (Player pl : this.zone.getNotBosses()) {
            if (Util.isTrue(1, 5)) {
                this.chat("Úm ba la xì bùa");
                EffectSkillService.gI().setSocola(pl, System.currentTimeMillis(), 30000);
                Service.gI().Send_Caitrang(pl);
                ItemTimeService.gI().sendItemTime(pl, 4133, 30);
            }
        }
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
                if (this.currentLevel == 0 && Util.canDoWithTime(lastTimePetrify, 10000)) {
                    petrifyPlayersInTheMap();
                    this.lastTimePetrify = System.currentTimeMillis();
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
                LoggerFactory.getLogger(Mabu2H.class).error("Unhandled exception in Mabu2H.attack", ex);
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
        if (this.isDie()) {
            return 0;
        }
        if (plAtt != null && plAtt.isPl() && Util.isTrue(1, 5)) {
            plAtt.fightMabu.changePercentPoint((byte) 1);
        }
        if (this.currentLevel == this.data.length - 1
                && plAtt != null && plAtt.playerSkill != null && plAtt.playerSkill.skillSelect != null
                && plAtt.playerSkill.skillSelect.template.id != Skill.QUA_CAU_KENH_KHI) {
            long preview = damage > 0 ? applyDbDamageMeta(damage, piercing) : 0;
            if (preview >= this.nPoint.hp) {
                return 0;
            }
        }
        long dealt = super.injured(plAtt, damage, piercing, isMobAttack);
        if (this.isDie() && this.zone != null) {
            Boss boss = BossRegistry.gI().bucket(BossBucketType.FINAL_BOSS).getBossById(BossID.SUPERBU, 128, this.zone.zoneId);
            if (boss != null) {
                boss.changeStatus(BossStatus.DIE);
            }
        }
        return dealt;
    }

    @Override
    public void die(Player plKill) {
        if (plKill != null) {
            List<Player> pls = new ArrayList<>();
            List<Player> players = this.maBuEat;
            for (Player pl : players) {
                pls.add(pl);
            }
            for (Player pl : pls) {
                if (pl.zone != null && pl.zone.map.mapId == 128) {
                    ChangeMapService.gI().changeMap(pl, 127, this.zone.zoneId, -1, 312);
                }
            }
            players.clear();
            handleBossRewards(plKill);
            ServerNotify.gI().notify(plKill.name + ": Đã tiêu diệt được " + this.name + " mọi người đều ngưỡng mộ.");
        }
        this.changeStatus(BossStatus.DIE);
    }

}
