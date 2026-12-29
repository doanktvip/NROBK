package nro.domain.boss.tournament;



import org.slf4j.LoggerFactory;
import nro.consts.ConstRatio;
import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.boss.manager.OtherBossManager;
import nro.consts.BossStatus;
import nro.consts.BossType;
import nro.consts.ConstSuperRank;
import nro.domain.player.CombatFormula;
import nro.domain.player.Player;
import nro.domain.player.StatCalculator;
import nro.domain.skill.EffectSkillService;
import nro.domain.player.PlayerService;
import nro.domain.common.Service;
import nro.domain.skill.SkillService;
import nro.domain.world.map.ChangeMapService;
import nro.domain.item.UseItem;
import nro.utils.SkillUtil;
import nro.utils.Util;
import nro.domain.skill.Skill;

public abstract class SuperRankBoss extends Boss {

    protected Player playerAtt;
    protected Player player;
    protected long timeJoinMap;
    private long lastTimeEatPea;

    public SuperRankBoss(BossType SuperRank, int id, BossData data) throws Exception {
        super(SuperRank, id, data);
        this.bossStatus = BossStatus.RESPAWN;
    }

    @Override
    public void checkPlayerDie(Player pl) {

    }

    @Override
    public void afk() {
        if (!(playerAtt != null && playerAtt.location != null && playerAtt.zone != null && this.zone != null && this.zone.equals(playerAtt.zone))) {
            this.leaveMap();
        }
    }

    protected void goToXY(int x, int y, boolean isTeleport) {
        if (!isTeleport) {
            byte dir = (byte) (this.location.x - x < 0 ? 1 : -1);
            byte move = (byte) Util.nextInt(50, 100);
            PlayerService.gI().playerMove(this, this.location.x + (dir == 1 ? move : -move), y);
        } else {
            ChangeMapService.gI().changeMapYardrat(this, this.zone, x, y);
        }
    }

    @Override
    public void attack() {
        try {
            if (playerAtt != null && playerAtt.location != null && playerAtt.zone != null && this.zone != null && this.zone.equals(playerAtt.zone)) {
                if (this.isDie() || playerAtt.lostByDeath) {
                    return;
                }
                if (Util.isTrue(1, 20)) {
                    goToPlayer(playerAtt, false);
                }
                this.nPoint.mp = this.nPoint.mpMax;
                if (Util.canDoWithTime(lastTimeEatPea, 5000) && this.nPoint.hp < this.nPoint.hpMax) {
                    UseItem.gI().eatPea(this);
                    lastTimeEatPea = System.currentTimeMillis();
                }
                this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                if (playerAtt.effectSkill.isHaveEffectSkill()) {
                    switch (this.playerSkill.skillSelect.template.id) {
                        case Skill.KHIEN_NANG_LUONG, Skill.THAI_DUONG_HA_SAN, Skill.THOI_MIEN, Skill.TROI ->
                            this.playerSkill.skillSelect = this.playerSkill.skills.get(0);
                    }
                }
                if (this.effectSkill.isShielding && this.nPoint.hp > this.nPoint.hpMax / 100 * 50) {
                    switch (this.playerSkill.skillSelect.template.id) {
                        case Skill.THAI_DUONG_HA_SAN, Skill.THOI_MIEN, Skill.TROI ->
                            this.playerSkill.skillSelect = this.playerSkill.skills.get(0);
                    }
                }
                if (Util.getDistance(this, playerAtt) <= this.getRangeCanAttackWithSkillSelect()) {
                    if (Util.isTrue(15, ConstRatio.PER100) && SkillUtil.isUseSkillChuong(this)) {
                        goToXY(playerAtt.location.x + (Util.getOne(-1, 1) * Util.nextInt(20, 80)), Util.nextInt(10) % 2 == 0 ? playerAtt.location.y : playerAtt.location.y - Util.nextInt(0, 50), false);
                    }
                    SkillService.gI().useSkill(this, playerAtt, null, -1, null);
                    checkPlayerDie(playerAtt);
                } else {
                    SkillService.gI().useSkill(this, playerAtt, null, -1, null);
                    goToPlayer(playerAtt, false);
                }
            } else {
                this.leaveMap();
            }
        } catch (Exception ex) {
            LoggerFactory.getLogger(SuperRankBoss.class).error("Unhandled exception", ex);
        }
    }

    protected void goToPlayer(Player pl, boolean isTeleport) {
        goToXY(pl.location.x, pl.location.y, isTeleport);
    }

    @Override
    public void joinMap() {
        if (playerAtt.zone != null) {
            this.zone = playerAtt.zone;
            this.pet = player.pet;
            this.itemTime = player.itemTime;
            this.inventory = player.inventory;
            this.idMark = player.idMark;
            this.effectSkill = player.effectSkill;
            this.effectSkill.setPlayer(this);
            this.effectSkin = player.effectSkin;
            this.effectSkin.setPlayer(this);
            this.fusion = player.fusion;
            this.playerIntrinsic = player.playerIntrinsic;
            this.rewardBlackBall = player.rewardBlackBall;
            this.setClothes = player.setClothes;
            this.setClothes.setup();
            if (this.pet != null) {
                this.pet.setClothes.setup();
            }
            this.nPoint = player.nPoint;
            this.nPoint.setPlayer(this);
            this.fusion = player.fusion;
            this.fusion.setPlayer(this);
            this.nPoint.calPoint();
            ChangeMapService.gI().changeMap(this, this.zone, 434, 264);
        }
    }

    protected void immortalHpMp() {
        this.nPoint.hp = this.nPoint.hpMax;
        this.nPoint.mp = this.nPoint.mpMax;
    }

    @Override
    public void update() {
        try {
            super.updateInfo();
            if ((this.effectSkill != null && this.effectSkill.isHaveEffectSkill()) || (this.newSkill != null && this.newSkill.isStartSkillSpecial)) {
                return;
            }
            switch (this.bossStatus) {
                case RESPAWN:
                    this.respawn();
                    this.changeStatus(BossStatus.JOIN_MAP);
                case JOIN_MAP:
                    joinMap();
                    if (this.zone != null) {
                        changeStatus(BossStatus.AFK);
                        timeJoinMap = System.currentTimeMillis();
                        this.immortalHpMp();
                        Service.gI().Send_Info_NV(this);
                    }
                    break;
                case AFK:
                    afk();
                    break;
                case ACTIVE:
                    if (this.playerSkill.prepareTuSat || this.playerSkill.prepareLaze || this.playerSkill.prepareQCKK) {
                        break;
                    } else {
                        this.attack();
                    }
                    break;
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(SuperRankBoss.class).error("Unhandled exception", e);
        }
    }

    protected void notifyPlayeKill(Player player) {

    }

    @Override
    public synchronized long injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (plAtt != null && plAtt.effectSkill != null && plAtt.effectSkill.isBinh
                    && !Util.canDoWithTime(plAtt.effectSkill.lastTimeUpBinh, 3000)) {
                return 0;
            }
            if (plAtt != null && plAtt.isPl() && this.maBuHold != null && this.zone != null && this.zone.map.mapId == 128) {
                this.precentMabuHold++;
                damage = 1;
            }
            if (plAtt != null && this.nPoint.islinhthuydanhbac) {
                Service.gI().sendThongBao(plAtt, "Không thể tấn công! Vì người chơi này đã nạp lần đầu!");
                return 0;
            }

            if (plAtt != null && plAtt.playerSkill != null && plAtt.playerSkill.skillSelect != null) {
                switch (plAtt.playerSkill.skillSelect.template.id) {
                    case Skill.KAMEJOKO:
                    case Skill.MASENKO:
                    case Skill.ANTOMIC:
                    case Skill.LIEN_HOAN:
                        if (this.nPoint.voHieuChuong > 0) {
                            int pct = Math.min(this.nPoint.voHieuChuong, StatCalculator.MAX_VO_HIEU_CHUONG_PERCENT);
                            PlayerService.gI().hoiPhuc(this, Math.max(1L, damage * pct / 100L), 0);
                            return 0;
                        }
                        break;
                }
            }

            boolean canDodge = isMobAttack;
            int attackerAccuracy = 0;
            if (plAtt != null && !isMobAttack && plAtt.playerSkill != null && plAtt.playerSkill.skillSelect != null) {
                switch (plAtt.playerSkill.skillSelect.template.id) {
                    case Skill.KAMEJOKO:
                    case Skill.MASENKO:
                    case Skill.ANTOMIC:
                    case Skill.DRAGON:
                    case Skill.DEMON:
                    case Skill.GALICK:
                    case Skill.LIEN_HOAN:
                    case Skill.KAIOKEN:
                    case Skill.QUA_CAU_KENH_KHI:
                    case Skill.MAKANKOSAPPO:
                    case Skill.DICH_CHUYEN_TUC_THOI:
                        canDodge = true;
                        if (plAtt.nPoint != null) {
                            attackerAccuracy = plAtt.nPoint.tlchinhxac;
                        }
                        break;
                    default:
                        canDodge = false;
                        break;
                }
            }
            if (canDodge) {
                int effectiveDodge = CombatFormula.calcEffectiveDodge(
                        this.nPoint.tlNeDon,
                        this.nPoint.xinbatoDodgePct,
                        this.nPoint.tlNeDonBuffXinbato,
                        attackerAccuracy,
                        StatCalculator.MAX_DODGE_PERCENT);
                if (effectiveDodge > 0 && Util.isTrue(effectiveDodge, 100)) {
                    return 0;
                }
            }

            int attackerArmorPen = (plAtt != null && plAtt.nPoint != null) ? plAtt.nPoint.tlXuyenGiap : 0;
            int attackerTrueDmgPct = (plAtt != null && plAtt.nPoint != null) ? plAtt.nPoint.tlSatThuongChuan : 0;
            damage = CombatFormula.computeDefenseDamage(
                    damage,
                    this.nPoint.def,
                    attackerArmorPen,
                    attackerTrueDmgPct,
                    piercing,
                    this.nPoint.tlGiamSatThuong,
                    this.nPoint.tlGiamSatThuongQuai,
                    isMobAttack);

            boolean isUseGX = false;
            if (!piercing && plAtt != null && plAtt.playerSkill.skillSelect != null) {
                switch (plAtt.playerSkill.skillSelect.template.id) {
                    case Skill.KAMEJOKO:
                    case Skill.MASENKO:
                    case Skill.ANTOMIC:
                    case Skill.DRAGON:
                    case Skill.DEMON:
                    case Skill.GALICK:
                    case Skill.LIEN_HOAN:
                    case Skill.KAIOKEN:
                    case Skill.QUA_CAU_KENH_KHI:
                    case Skill.MAKANKOSAPPO:
                    case Skill.DICH_CHUYEN_TUC_THOI:
                        isUseGX = true;
                        break;
                }
            }
            if (isUseGX && this.itemTime != null) {
                if (this.itemTime.isUseGiapXen && !this.itemTime.isUseGiapXen2) {
                    damage /= 2;
                }
                if (this.itemTime.isUseGiapXen2) {
                    damage = damage / 100 * 40;
                }
            }

            if (!piercing && effectSkill.isShielding && !isMobAttack) {
                if (this.idMark != null) {
                    this.idMark.setDamePST((int) Math.min(damage, 2_147_483_647L));
                }
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = 1;
            }
            damage = Math.min(damage, 2_147_483_647L);
            this.nPoint.subHP(damage);
            if (plAtt != null && isDie()) {
                setDie(plAtt);
            }

            return (int) damage;
        } else {
            return 0;
        }
    }

    @Override
    public void die(Player plKill) {
        this.changeStatus(BossStatus.DIE);
    }

    @Override
    public void leaveMap() {
        if (playerAtt.location != null && playerAtt != null && playerAtt.zone != null && this.zone != null && this.zone.equals(playerAtt.zone) && !playerAtt.lostByDeath) {
            Service.gI().chat(this, ConstSuperRank.TEXT_CLONE_THUA);
        } else {
            Service.gI().chat(this, ConstSuperRank.TEXT_CLONE_THANG);
        }
        ChangeMapService.gI().exitMap(this);
        if (this.player != null) {
            this.player.dispose();
        }
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
        OtherBossManager.gI().removeBoss(this);
        this.dispose();
    }
}
