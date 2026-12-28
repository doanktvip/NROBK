package nro.domain.world.mob;
import nro.domain.world.map.Zone;
import nro.domain.player.Player;
import nro.utils.SkillUtil;
import nro.domain.common.Service;
import nro.utils.Util;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MobMe extends Mob {

    private static final Logger LOG = LoggerFactory.getLogger(MobMe.class);

    private Player player;
    private final long lastTimeSpawn;
    private final int timeSurvive;

    public MobMe(Player player) {
        super();
        this.player = player;
        this.id = (int) player.id;
        int level = player.playerSkill.getSkillbyId(12).point;
        this.tempId = SkillUtil.getTempMobMe(level);
        this.point.maxHp = (int) Math.min(SkillUtil.getHPMobMe(player.nPoint.hpMax, level), 2_147_483_647);
        this.point.dame = (int) Math.min(SkillUtil.getHPMobMe(player.nPoint.getDameAttack(false), level), 2_147_483_647);
        this.point.hp = this.point.maxHp;
        this.zone = player.zone;
        this.lastTimeSpawn = System.currentTimeMillis();
        this.timeSurvive = SkillUtil.getTimeSurviveMobMe(level);
        spawn();
    }

    @Override
    public void update() {
        if (Util.canDoWithTime(lastTimeSpawn, timeSurvive) && this.player.setClothes.pikkoroDaimao != 5) {
            this.mobMeDie();
            this.dispose();
        }
    }

    public void attack(Player pl, Mob mob, boolean miss) {
        if (this.player == null) {
            return;
        }
        Message msg = null;
        try {
            if (pl != null) {
                long dame = !miss ? this.point.dame : 0;
                if ((pl.nPoint.hp > dame && pl.nPoint.hp > pl.nPoint.hpMax * 0.05) || this.player.setClothes.pikkoroDaimao == 5) {
                    long dameHit = pl.injured(this.player, dame, true, true);
                    msg = new Message(-95);
                    msg.writer().writeByte(2);
                    msg.writer().writeInt(this.id);
                    msg.writer().writeInt((int) pl.id);
                    msg.writer().writeLong(dameHit);
                    msg.writer().writeLong(pl.nPoint.hp);
                    Service.gI().sendMessAllPlayerInMap(this.player, msg);
                    msg.cleanup();
                    msg = null;
                }
            }

            if (mob != null) {
                if (mob.point.gethp() > this.point.dame) {
                    long tnsm = mob.getTiemNangForPlayer(this.player, this.point.dame);
                    msg = new Message(-95);
                    msg.writer().writeByte(3);
                    msg.writer().writeInt(this.id);
                    msg.writer().writeInt((int) mob.id);
                    mob.point.sethp(mob.point.gethp() - this.point.dame);
                    msg.writer().writeLong(mob.point.gethp());
                    msg.writer().writeLong(this.point.dame);
                    Service.gI().sendMessAllPlayerInMap(this.player, msg);
                    msg.cleanup();
                    msg = null;
                    Service.gI().addSMTN(player, (byte) 2, tnsm, true);
                }
            }
        } catch (Exception e) {
            LOG.warn("Failed during MobMe attack for owner {}", player != null ? player.name : "null", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    //tạo mobme
    public void spawn() {
        if (this.player == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-95);
            msg.writer().writeByte(0);//type
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(this.tempId);
            msg.writer().writeLong(this.point.hp);// hp mob
            Service.gI().sendMessAllPlayerInMap(this.player, msg);
        } catch (Exception e) {
            LOG.warn("Failed to broadcast MobMe spawn for owner {}", player.name, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void goToMap(Zone zone) {
        if (zone != null) {
            this.removeMobInMap();
            this.zone = zone;
        }
    }

    //xóa mobme khỏi map
    private void removeMobInMap() {
        if (this.player == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-95);
            msg.writer().writeByte(7);//type
            msg.writer().writeInt((int) player.id);
            Service.gI().sendMessAllPlayerInMap(this.player, msg);
        } catch (Exception e) {
            LOG.warn("Failed to remove MobMe from map for owner {}", player.name, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void mobMeDie() {
        if (this.player == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-95);
            msg.writer().writeByte(6);//type
            msg.writer().writeInt((int) player.id);
            Service.gI().sendMessAllPlayerInMap(this.player, msg);
        } catch (Exception e) {
            LOG.warn("Failed to broadcast MobMe death for owner {}", player.name, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    @Override
    public synchronized void injured(Player plAtt, long damage, boolean dieWhenHpFull) {
        if (this.player == null || plAtt == null || plAtt.playerSkill == null
                || plAtt.playerSkill.skillSelect == null || plAtt.playerSkill.skillSelect.template == null) {
            return;
        }
        Message msg = null;
        try {
            if (damage > point.maxHp / 20) {
                damage = point.maxHp / 20;
            }
            point.hp -= damage;
            msg = new Message(-95);
            msg.writer().writeByte(5);//type
            msg.writer().writeInt((int) plAtt.id);
            msg.writer().writeByte(plAtt.playerSkill.skillSelect.template.id); // id skill
            msg.writer().writeInt(id); //mob id
            msg.writer().writeLong(damage);
            msg.writer().writeLong(point.hp);
            Service.gI().sendMessAllPlayerInMap(this.player, msg);
            msg.cleanup();
            msg = null;
            if (isDie()) {
                mobMeDie();
                dispose();
            }
        } catch (Exception e) {
            LOG.warn("Failed processing MobMe injury for owner {}", player != null ? player.name : "null", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void dispose() {
        if (this.player != null) {
            this.player.mobMe = null;
            this.player = null;
        }
    }
}
