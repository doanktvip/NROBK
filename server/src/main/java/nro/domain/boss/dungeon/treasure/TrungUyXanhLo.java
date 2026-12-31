package nro.domain.boss.dungeon.treasure;


import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.boss.BossID;
import nro.domain.boss.BossStatus;
import nro.consts.ConstPlayer;
import nro.domain.boss.manager.TreasureUnderSeaManager;
import static nro.domain.boss.BossType.BDKB;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.Zone;
import nro.domain.player.Player;
import nro.domain.skill.Skill;
import nro.domain.common.Service;
import nro.domain.task.TaskService;
import nro.domain.world.map.ChangeMapService;
import nro.utils.Util;

public class TrungUyXanhLo extends Boss {

    private static final int[][] FULL_DEMON = new int[][]{{Skill.DEMON, 1}, {Skill.DEMON, 2}, {Skill.DEMON, 3}, {Skill.DEMON, 4}, {Skill.DEMON, 5}, {Skill.DEMON, 6}, {Skill.DEMON, 7}};

    public TrungUyXanhLo(Zone zone, int level, int dame, int hp) throws Exception {
        super(BDKB, BossID.TRUNG_UY_XANH_LO, BossData.builder()
                .name("Trung úy Xanh Lơ")
                .gender(ConstPlayer.TRAI_DAT)
                .outfit(new short[]{135, 136, 137, -1, -1, -1})
                .dame(dame)
                .hp(new long[]{hp})
                .mapJoin(new int[]{103})
                .skillTemp((int[][]) Util.addArray(FULL_DEMON))
                .textM(new String[]{"|-1|Các ngươi tới số rồi mới gặp phải ta",
                    "|-1|He he he",
                    "|-1|Xem các ngươi mạnh đến đâu"})
                .secondsRest(60)
                .build());
        this.zone = zone;
    }

    @Override
    public void reward(Player plKill) {
        int diem = 5;
        plKill.event.addEventPoint(diem);
        Service.gI().sendThongBao(plKill, "+5 Point");
        if (Util.isTrue(100, 100)) {
            ItemMap it = new ItemMap(this.zone, 705, 1, this.location.x, this.zone.map.yPhysicInTop(this.location.x,
                    this.location.y - 24), plKill.id);
            Service.gI().dropItemMap(this.zone, it);         
    }    }

    @Override
    public void joinMap() {
        ChangeMapService.gI().changeMap(this, this.zone, 198, 456);
        this.changeStatus(BossStatus.CHAT_S);
    }

    @Override
    public void doneChatS() {
        this.changeStatus(BossStatus.AFK);
        Service.gI().setPos(this, 198, 456);
    }

    @Override
    public void afk() {
        Player pl = getPlayerAttack();
        if (pl == null || pl.isDie()) {
            return;
        }
        if (Util.getDistance(this, pl) <= 200) {
            this.changeStatus(BossStatus.ACTIVE);
        }
    }

    @Override
    public void die(Player plKill) {
        if (plKill != null) {
            handleBossRewards(plKill);
        }
        this.changeStatus(BossStatus.DIE);
    }

    @Override
    public void leaveMap() {
        ChangeMapService.gI().exitMap(this);
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
        TreasureUnderSeaManager.gI().removeBoss(this);
        this.dispose();
    }
}
