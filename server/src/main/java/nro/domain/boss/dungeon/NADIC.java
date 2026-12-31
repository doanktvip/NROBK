package nro.domain.boss.dungeon;



import org.slf4j.LoggerFactory;
import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.boss.BossID;
import nro.domain.boss.BossStatus;
import nro.consts.ConstPlayer;
import nro.domain.boss.manager.SnakeWayManager;
import static nro.domain.boss.BossType.CON_DUONG_RAN_DOC;
import nro.domain.clan.Clan;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.Zone;
import nro.domain.player.Player;
import nro.domain.skill.Skill;
import nro.domain.common.Service;
import nro.domain.skill.SkillService;
import nro.domain.world.map.ChangeMapService;
import nro.utils.SkillUtil;
import nro.utils.Util;

public class NADIC extends Boss {

    private Clan clan;

    private long lastTimeTTNL;

    public NADIC(Zone zone, Clan clan, int dame, int hp) throws Exception {
        super(CON_DUONG_RAN_DOC, BossID.NADIC, BossData.builder()
                .name("Nađíc")
                .gender(ConstPlayer.XAYDA)
                .outfit(new short[]{648, 649, 650, -1, -1, -1})
                .dame(10000L + dame)
                .hp(new long[]{500000L + hp})
                .mapJoin(new int[]{144})
                .skillTemp(new int[][]{
                    {Skill.GALICK, 7, 1000},
                    {Skill.TAI_TAO_NANG_LUONG, 5, 10000}})
                .textE(new String[]{"|-1|Sếp hãy giết nó, trả thù cho em!"})
                .secondsRest(60)
                .build());
        this.zone = zone;
        this.clan = clan;
    }

    @Override
    public void reward(Player plKill) {
        if (Util.isTrue(100, 100)) {
            ItemMap it = new ItemMap(this.zone, 19, 1, this.location.x, this.zone.map.yPhysicInTop(this.location.x,
                    this.location.y - 24), plKill.id);
            Service.gI().dropItemMap(this.zone, it);
        }
    }

    @Override
    public void afk() {
        if (this.clan == null || this.clan.ConDuongRanDoc == null) {
            this.leaveMap();
            return;
        }
        if (this.clan.ConDuongRanDoc.getNumBossAlive() < 3) {
            this.changeStatus(BossStatus.ACTIVE);
        }
    }

    @Override
    public void joinMap() {
        ChangeMapService.gI().changeMap(this, this.zone, 470, 312);
        this.changeStatus(BossStatus.AFK);
    }

    @Override
    public void die(Player plKill) {
        for (Boss boss : clan.ConDuongRanDoc.bosses) {
            if (boss.id == BossID.CADICH) {
                boss.moveTo(boss.location.x + this.location.x > boss.location.x ? - 100 : 100, this.location.y);
                break;
            }
        }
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
        SnakeWayManager.gI().removeBoss(this);
        this.dispose();
    }

    @Override
    public void attack() {
        if (!this.effectSkill.isCharging && Util.canDoWithTime(this.lastTimeAttack, 100) && this.typePk == ConstPlayer.PK_ALL) {
            this.lastTimeAttack = System.currentTimeMillis();
            try {
                Player pl = getPlayerAttack();
                if (pl == null || pl.isDie()) {
                    return;
                }
                this.playerSkill.skillSelect = this.playerSkill.skills.get(0);
                if (Util.isTrue(1, 20) && Util.canDoWithTime(lastTimeTTNL, 10000)) {
                    this.playerSkill.skillSelect = this.playerSkill.skills.get(1);
                    this.chat("Ốp la...Xay da da!");
                    this.lastTimeTTNL = System.currentTimeMillis();
                }
                if (Util.getDistance(this, pl) <= this.getRangeCanAttackWithSkillSelect()) {
                    if (Util.isTrue(5, 20)) {
                        if (SkillUtil.isUseSkillChuong(this)) {
                            this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(20, 200)),
                                    Util.nextInt(10) % 2 == 0 ? pl.location.y : pl.location.y - Util.nextInt(0, 70));
                        } else {
                            this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(10, 40)),
                                    Util.nextInt(10) % 2 == 0 ? pl.location.y : pl.location.y - Util.nextInt(0, 50));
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
                LoggerFactory.getLogger(NADIC.class).error("Unhandled exception", ex);
            }
        }
    }
}
