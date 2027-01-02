package nro.domain.boss.world.others;

import nro.domain.boss.AppearType;
import nro.domain.boss.BossStatus;
import nro.consts.ConstPlayer;
import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.map.MapService;
import nro.utils.Util;

import static nro.domain.boss.BossType.SKILL_SUMMONED;

/**
 * Summoned Death Beam entity triggered by {@code Skill.BOSS_DEATH_BEAM (101)}.
 * Chases a target in the owner boss's zone and cleanly exits when expired or when
 * the owner dies / leaves the map.
 */
public class DeathBeam extends Boss {

    private static final BossData BEAM_DATA = BossData.builder()
            .name("$")
            .gender(ConstPlayer.XAYDA)
            .outfit(new short[]{609, 610, 611, -1, -1, -1})
            .dame(1000)
            .hp(new long[]{500})
            .mapJoin(new int[]{6})
            .typeAppear(AppearType.CALL_BY_ANOTHER)
            .build();

    private long st;
    private Player playerAtt;
    public Player playerUseSkill;
    private boolean leaveMap;
    private long lastTimeMove;
    private boolean playerKill;
    private long lastTimeUpdate;

    public DeathBeam(int beamId, Boss owner) throws Exception {
        super(SKILL_SUMMONED, beamId, BEAM_DATA);
        this.parentBoss = owner;
        this.playerUseSkill = owner;
    }

    public long getLastTimeMove() {
        return lastTimeMove;
    }

    @Override
    public void reward(Player plKill) {
        // Summoned skill entity — never drops items or points.
    }

    @Override
    public void joinMap() {
        if (this.parentBoss == null || this.parentBoss.zone == null || this.parentBoss.isDie()) {
            this.leaveMap();
            return;
        }
        long now = System.currentTimeMillis();
        this.st = now;
        this.lastTimeMove = now;
        this.lastTimeUpdate = now;
        this.zone = this.parentBoss.zone;
        ChangeMapService.gI().changeMap(this, this.zone,
                this.parentBoss.location.x + Util.nextInt(-100, 100), 300);
        Service.gI().sendFlagBag(this);
        this.playerAtt = this.getPlayerAttack();
        this.leaveMap = false;
        this.playerKill = false;
        this.changeStatus(BossStatus.ACTIVE);
    }

    @Override
    public void active() {
        this.attack();
    }

    @Override
    public void autoLeaveMap() {
        if (this.parentBoss == null || this.parentBoss.zone == null || this.parentBoss.isDie()) {
            this.leaveMap();
            return;
        }
        if (!leaveMap) {
            if (Util.canDoWithTime(st, 14600)) {
                leaveMap = true;
            }
        } else {
            if (Util.canDoWithTime(lastTimeMove, 500)) {
                this.lastTimeMove = System.currentTimeMillis();
                this.location.y -= 30;
                this.moveTo(this.location.x, this.location.y);
                if (this.location.y < 0) {
                    this.leaveMap();
                }
            }
        }
    }

    @Override
    public void moveTo(int x, int y) {
        this.location.x = x;
        this.location.y = y;
        if (this.zone != null) {
            MapService.gI().sendPlayerMove(this);
        }
    }

    @Override
    public void afk() {
        if (this.parentBoss == null || this.parentBoss.zone == null || this.parentBoss.isDie()) {
            this.leaveMap();
            return;
        }
        if (Util.canDoWithTime(lastTimeUpdate, 3000)) {
            if (Util.isTrue(1, 2)) {
                this.playerAtt = this.getPlayerAttack();
                this.changeStatus(BossStatus.ACTIVE);
            }
            this.lastTimeUpdate = System.currentTimeMillis();
        }
    }

    @Override
    public void moveToPlayer(Player pl) {
        if (pl != null && pl.location != null) {
            int move = Math.abs(this.location.x - pl.location.x);
            int dir = this.location.x - pl.location.x > 0 ? -1 : 1;
            int x = this.location.x + dir * 30;
            if (move < 30) {
                x = pl.location.x;
            }
            moveTo(x, pl.location.y);
        }
    }

    @Override
    public void attack() {
        if (leaveMap) {
            return;
        }
        if (this.parentBoss == null || this.parentBoss.zone == null || this.parentBoss.isDie()) {
            this.leaveMap();
            return;
        }
        if (playerAtt == null || playerAtt.location == null || playerAtt.isDie()
                || playerAtt.zone == null || !playerAtt.zone.equals(this.zone)) {
            this.changeStatus(BossStatus.AFK);
            return;
        }
        if (Util.canDoWithTime(lastTimeMove, 500)) {
            this.lastTimeMove = System.currentTimeMillis();
            this.moveToPlayer(playerAtt);
        }
        if (Math.abs(this.location.x - playerAtt.location.x) < 5 && Util.canDoWithTime(st, 500)) {
            Service.gI().setPos(this, playerAtt.location.x, playerAtt.location.y);
            if (!playerKill) {
                setDie();
                playerKill = true;
                leaveMap = true;
            }
        }
    }

    @Override
    public void leaveMap() {
        if (this.zone != null) {
            ChangeMapService.gI().exitMap(this);
        }
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
    }

    @Override
    public synchronized long injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        return 0;
    }

    @Override
    public void setDie() {
        if (playerAtt != null) {
            playerAtt.injured(this.playerUseSkill, 2_100_000_000, true, false);
        }
    }
}
