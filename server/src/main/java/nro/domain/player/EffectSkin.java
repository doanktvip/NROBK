package nro.domain.player;

import java.util.ArrayList;
import java.util.List;
import lombok.Setter;
import nro.consts.ConstOption;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.skill.EffectSkillService;
import nro.domain.skill.Skill;
import nro.domain.world.map.MapService;
import nro.domain.world.mob.Mob;
import nro.utils.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Xử lý các hiệu ứng trang bị/cải trang chạy theo chu kỳ khớp chuẩn {@link ConstOption} (0..112).
 *
 * @author By Mr Blue
 */
public class EffectSkin {

    private static final Logger LOG = LoggerFactory.getLogger(EffectSkin.class);

    public static final String[] textOdo = new String[]{
        "Hôi quá, tránh xa ta ra", "Biến đi", "Trời ơi đồ ở dơ",
        "Thúi quá", "Mùi gì hôi quá"
    };

    public static final String[] textXinbato = new String[]{
        "Im đi, ông xinbato", "Thôi ông câm mẹ mồm đi", "Phân tâm quá",
        "Phân tâm quá", "Phân tâm quá"
    };

    private static final String[] textThoBulma = new String[]{
        "Wow, sexy quá"
    };

    private static final String[] textBuffSD = new String[]{
        "Wow! Sexy quá"
    };

    @Setter
    private Player player;

    public EffectSkin(Player player) {
        this.player = player;
        this.xHPKI = 1;
        this.xDame = 1;
    }

    public long lastTimeAttack;
    public long lastTimeVoHinh;
    private long lastTimeOdo;
    private long lastTimeXinbato;
    private long lastTimeAura;
    private long lastTimeCuteHeal;
    private long lastTimeBienCaRot;
    private long lastTimeBienSocola;
    private long lastTimeMaPhongBa;
    private long lastTimeXenHutHpKi;

    public long lastTimeAddTimeTrainArmor;
    public long lastTimeSubTimeTrainArmor;

    public boolean isVoHinh;

    public long lastTimeXHPKI;
    public int xHPKI;

    public long lastTimeXDame;
    public int xDame;

    public long lastTimeUpdateCTHT;

    private long lastTimeTanHinh;
    private long lastTimeLamCham;
    private long lastTimeHoaDa;
    public long lastTimeXChuong;
    public boolean isXChuong;
    public boolean isXDame;

    public void update() {
        if (this.player == null) {
            return;
        }
        updateVoHinh();
        if (!this.player.isDie() && this.player.zone != null && !MapService.gI().isMapOffline(this.player.zone.map.mapId)) {
            updateHutHpKi();
            updateHoaDa();
            updateBienCaRot();
            updateCuteHeal();
            updateBienSocola();
            updateHoiDebuff();
            updateXinbatoDodge();
            updateAuraBuff();
            updateMaPhongBa();
            updateTanHinh();
            updateLamCham();
            updateXChuong();
        }
        if (!this.player.isBoss && !this.player.isPet && !player.isNewPet) {
            updateTrainArmor();
        }
        if (xHPKI != 1 && Util.canDoWithTime(lastTimeXHPKI, 1_800_000)) {
            xHPKI = 1;
            Service.gI().point(player);
        }
        if (xDame != 1 && Util.canDoWithTime(lastTimeXDame, 1_800_000)) {
            xDame = 1;
            Service.gI().point(player);
        }
        updateCTHaiTac();
    }

    private void updateCTHaiTac() {
        if (this.player.setClothes == null || this.player.setClothes.ctHaiTac == -1
                || this.player.zone == null
                || !Util.canDoWithTime(lastTimeUpdateCTHT, 5_000)) {
            return;
        }
        int idx = this.player.setClothes.ctHaiTac - 618;
        if (idx < 0 || idx >= 9) {
            return;
        }
        int count = 0;
        int[] cts = new int[9];
        cts[idx] = this.player.setClothes.ctHaiTac;
        List<Player> players = new ArrayList<>();
        players.add(player);
        try {
            List<Player> notBosses = player.zone.getNotBosses();
            for (int i = notBosses.size() - 1; i >= 0; i--) {
                Player pl = notBosses.get(i);
                if (pl != null && !player.equals(pl) && pl.setClothes != null && pl.setClothes.ctHaiTac != -1
                        && Util.getDistance(player, pl) <= 300) {
                    int plIdx = pl.setClothes.ctHaiTac - 618;
                    if (plIdx >= 0 && plIdx < cts.length) {
                        cts[plIdx] = pl.setClothes.ctHaiTac;
                        players.add(pl);
                    }
                }
            }
        } catch (Exception e) {
            LOG.warn("Error scanning CT Hai Tac players in zone", e);
        }
        for (int ctId : cts) {
            if (ctId != 0) {
                count++;
            }
        }
        for (int i = players.size() - 1; i >= 0; i--) {
            Player pl = players.get(i);
            if (pl == null || pl.inventory == null || pl.inventory.itemsBody == null || pl.inventory.itemsBody.size() <= 5) {
                continue;
            }
            Item ct = pl.inventory.itemsBody.get(5);
            if (ct != null && ct.isNotNullItem() && ct.template.id >= 618 && ct.template.id <= 626 && ct.itemOptions != null) {
                for (Item.ItemOption io : ct.itemOptions) {
                    if (io != null && io.optionTemplate != null && (io.optionTemplate.id == ConstOption.ATTACK_PERCENT
                            || io.optionTemplate.id == ConstOption.HP_PERCENT
                            || io.optionTemplate.id == ConstOption.KI_PERCENT)) {
                        io.param = count * 3;
                    }
                }
            }
            if (!pl.isPet && !pl.isNewPet && Util.canDoWithTime(lastTimeUpdateCTHT, 5_000)) {
                InventoryService.gI().sendItemBody(pl);
            }
            if (pl.effectSkin != null) {
                pl.effectSkin.lastTimeUpdateCTHT = System.currentTimeMillis();
            }
        }
    }

    /**
     * {@link ConstOption#DRAIN_HP_KI_AROUND_5S} (ID 24): Hút #% HP, KI xung quanh mỗi 5 giây.
     */
    private void updateHutHpKi() {
        try {
            if (this.player.nPoint == null) {
                return;
            }
            int param = this.player.nPoint.tlHutHpMpXQ;
            if (param <= 0 || !Util.canDoWithTime(lastTimeXenHutHpKi, 5_000)) {
                return;
            }
            if (player.nPoint.hp >= player.nPoint.hpMax && player.nPoint.mp >= player.nPoint.mpMax) {
                return;
            }
            long hpHut = 0;
            long mpHut = 0;

            List<Mob> mobs = this.player.zone.mobs;
            if (mobs != null) {
                for (int i = mobs.size() - 1; i >= 0; i--) {
                    Mob mob = mobs.get(i);
                    if (mob != null && mob.point != null && mob.point.gethp() > 1
                            && Util.getDistance(this.player, mob) <= 200) {
                        long subHp = mob.point.getHpFull() * param / 100L;
                        if (subHp >= mob.point.gethp()) {
                            subHp = mob.point.gethp() - 1;
                        }
                        if (subHp > 0) {
                            hpHut += subHp;
                            mob.injured(null, subHp, false);
                        }
                    }
                }
            }

            List<Player> playersMap = this.player.zone.getNotBosses();
            for (int i = playersMap.size() - 1; i >= 0; i--) {
                Player pl = playersMap.get(i);
                if (pl != null && pl.nPoint != null && !this.player.equals(pl) && !pl.isBoss && !pl.isDie()
                        && Util.getDistance(this.player, pl) <= 200) {
                    long subHp = pl.nPoint.hpMax * param / 100L;
                    long subMp = pl.nPoint.mpMax * param / 100L;
                    if (subHp >= pl.nPoint.hp) {
                        subHp = pl.nPoint.hp - 1;
                    }
                    if (subMp >= pl.nPoint.mp) {
                        subMp = pl.nPoint.mp - 1;
                    }
                    if (subHp > 0) {
                        hpHut += subHp;
                        pl.injured(null, subHp, true, false);
                    }
                    if (subMp > 0) {
                        mpHut += subMp;
                        pl.nPoint.subMP(subMp);
                    }
                    PlayerService.gI().sendInfoHpMpMoney(pl);
                    Service.gI().Send_Info_NV(pl);
                }
            }

            if (hpHut > 0 || mpHut > 0) {
                this.player.nPoint.addHp(hpHut);
                this.player.nPoint.addMp(mpHut);
                PlayerService.gI().sendInfoHpMpMoney(this.player);
                Service.gI().Send_Info_NV(this.player);
            }
            this.lastTimeXenHutHpKi = System.currentTimeMillis();
        } catch (Exception e) {
            LOG.warn("Error in updateHutHpKi for player {}", player.name, e);
        }
    }

    /**
     * {@link ConstOption#PETRIFY_AROUND_30S} (ID 34): Hóa đá mọi người xung quanh mỗi 30 giây.
     */
    private void updateHoaDa() {
        try {
            if (this.player.nPoint == null || !this.player.nPoint.isHoaDa
                    || !Util.canDoWithTime(lastTimeHoaDa, 30_000)) {
                return;
            }
            List<Player> playersMap = this.player.zone.getNotBosses();
            for (int i = playersMap.size() - 1; i >= 0; i--) {
                Player pl = playersMap.get(i);
                if (pl != null && pl.nPoint != null && !this.player.equals(pl) && !pl.isBoss && !pl.isDie()
                        && Util.getDistance(this.player, pl) <= 200) {
                    EffectSkillService.gI().setIsStone(pl, 6_000);
                }
            }
            this.lastTimeHoaDa = System.currentTimeMillis();
        } catch (Exception e) {
            LOG.warn("Error in updateHoaDa for player {}", player.name, e);
        }
    }

    /**
     * {@link ConstOption#CARROT_AROUND_30S} (ID 93): Biến Cà rốt mọi người xung quanh mỗi 30 giây
     * (tôn trọng {@link ConstOption#RESIST_CARROT} ID 112).
     */
    private void updateBienCaRot() {
        try {
            if (this.player.nPoint == null || !this.player.nPoint.isBienCaRot
                    || !Util.canDoWithTime(lastTimeBienCaRot, 30_000)) {
                return;
            }
            List<Player> playersMap = this.player.zone.getNotBosses();
            for (int i = playersMap.size() - 1; i >= 0; i--) {
                Player pl = playersMap.get(i);
                if (pl != null && pl.nPoint != null && !this.player.equals(pl) && !pl.isBoss && !pl.isDie()
                        && !pl.nPoint.isKhangCaRot && Util.getDistance(this.player, pl) <= 200) {
                    EffectSkillService.gI().setIsCarrot(pl, 6_000);
                }
            }
            this.lastTimeBienCaRot = System.currentTimeMillis();
        } catch (Exception e) {
            LOG.warn("Error in updateBienCaRot for player {}", player.name, e);
        }
    }

    /**
     * {@link ConstOption#CUTE_HEAL_AROUND_PERCENT} (ID 95): Cute hồi #% HP, KI cho bản thân và xung quanh.
     */
    private void updateCuteHeal() {
        try {
            if (this.player.nPoint == null) {
                return;
            }
            int pct = this.player.nPoint.cuteHealPct;
            if (pct <= 0 || !Util.canDoWithTime(lastTimeCuteHeal, 5_000)) {
                return;
            }
            List<Player> playersMap = this.player.zone.getNotBosses();
            for (int i = playersMap.size() - 1; i >= 0; i--) {
                Player pl = playersMap.get(i);
                if (pl != null && pl.nPoint != null && !pl.isBoss && !pl.isDie()
                        && (this.player.equals(pl) || Util.getDistance(this.player, pl) <= 200)) {
                    long hpHeal = Math.max(1L, pl.nPoint.hpMax * pct / 100L);
                    long mpHeal = Math.max(1L, pl.nPoint.mpMax * pct / 100L);
                    if (pl.nPoint.hp < pl.nPoint.hpMax || pl.nPoint.mp < pl.nPoint.mpMax) {
                        PlayerService.gI().hoiPhuc(pl, hpHeal, mpHeal);
                    }
                }
            }
            this.lastTimeCuteHeal = System.currentTimeMillis();
        } catch (Exception e) {
            LOG.warn("Error in updateCuteHeal for player {}", player.name, e);
        }
    }

    /**
     * {@link ConstOption#CHOCOLATE_AROUND_30S} (ID 96): Biến Sôcôla mọi người xung quanh mỗi 30 giây.
     */
    private void updateBienSocola() {
        try {
            if (this.player.nPoint == null || !this.player.nPoint.isBienSocola
                    || !Util.canDoWithTime(lastTimeBienSocola, 30_000)) {
                return;
            }
            long now = System.currentTimeMillis();
            List<Player> playersMap = this.player.zone.getNotBosses();
            for (int i = playersMap.size() - 1; i >= 0; i--) {
                Player pl = playersMap.get(i);
                if (pl != null && pl.nPoint != null && !this.player.equals(pl) && !pl.isBoss && !pl.isDie()
                        && Util.getDistance(this.player, pl) <= 200) {
                    EffectSkillService.gI().setSocola(pl, now, 6_000);
                    Service.gI().Send_Caitrang(pl);
                }
            }
            this.lastTimeBienSocola = now;
        } catch (Exception e) {
            LOG.warn("Error in updateBienSocola for player {}", player.name, e);
        }
    }

    /**
     * {@link ConstOption#STINKY_DEBUFF_AROUND_PERCENT} (ID 97): Hôi, giảm #% HP mọi người xung quanh.
     */
    private void updateHoiDebuff() {
        try {
            if (this.player.nPoint == null) {
                return;
            }
            int param = this.player.nPoint.tlHpGiamODo;
            if (param <= 0 || !Util.canDoWithTime(lastTimeOdo, 10_000)) {
                return;
            }
            List<Player> playersMap = this.player.zone.getNotBosses();
            for (int i = playersMap.size() - 1; i >= 0; i--) {
                Player pl = playersMap.get(i);
                if (pl != null && pl.nPoint != null && !this.player.equals(pl) && !pl.isBoss && !pl.isDie()
                        && Util.getDistance(this.player, pl) <= 200) {
                    long subHp = pl.nPoint.hpMax * param / 100L;
                    if (subHp >= pl.nPoint.hp) {
                        subHp = pl.nPoint.hp - 1;
                    }
                    if (subHp > 0) {
                        Service.gI().chat(pl, textOdo[Util.nextInt(0, textOdo.length - 1)]);
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        Service.gI().Send_Info_NV(pl);
                        pl.injured(null, subHp, true, false);
                    }
                }
            }
            this.lastTimeOdo = System.currentTimeMillis();
        } catch (Exception e) {
            LOG.warn("Error in updateHoiDebuff for player {}", player.name, e);
        }
    }

    /**
     * {@link ConstOption#XINBATO_DODGE_AROUND_10S} (ID 101): Xinbato tăng #% né đòn cho bản thân & xung quanh mỗi 10s.
     */
    private void updateXinbatoDodge() {
        try {
            if (this.player.nPoint == null) {
                return;
            }
            int addNeDon = this.player.nPoint.xinbatoDodgePct;
            if (addNeDon <= 0 || !Util.canDoWithTime(lastTimeXinbato, 10_000)) {
                return;
            }
            long now = System.currentTimeMillis();
            List<Player> playersMap = this.player.zone.getPlayers();
            for (int i = playersMap.size() - 1; i >= 0; i--) {
                Player pl = playersMap.get(i);
                if (pl != null && pl.nPoint != null && !pl.isDie()
                        && (this.player.equals(pl) || Util.getDistance(this.player, pl) <= 200)) {
                    int remainingHeadroom = Math.max(0, StatCalculator.MAX_DODGE_PERCENT - pl.nPoint.tlNeDon);
                    int buffNeDon = Math.min(addNeDon, remainingHeadroom);
                    if (buffNeDon > 0 && buffNeDon >= pl.nPoint.tlNeDonBuffXinbato) {
                        pl.nPoint.tlNeDonBuffXinbato = buffNeDon;
                        pl.nPoint.timeXinbatoBuff = now;
                        Service.gI().chat(pl, textXinbato[Util.nextInt(0, textXinbato.length - 1)]);
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        Service.gI().Send_Info_NV(pl);
                    }
                }
            }
            this.lastTimeXinbato = now;
        } catch (Exception e) {
            LOG.warn("Error in updateXinbatoDodge for player {}", player.name, e);
        }
    }

    /**
     * {@link ConstOption#AURA_ATTACK_PERCENT} (ID 65) & {@link ConstOption#AURA_HP_KI_PERCENT} (ID 66):
     * Aura tăng #% SĐ / HP, KI cho bản thân và đồng đội xung quanh.
     */
    private void updateAuraBuff() {
        try {
            if (this.player.nPoint == null) {
                return;
            }
            int damePct = Math.max(this.player.nPoint.auraDamePct, this.player.nPoint.tlSexyDame);
            int hpKiPct = this.player.nPoint.auraHpKiPct;
            if ((damePct <= 0 && hpKiPct <= 0) || !Util.canDoWithTime(lastTimeAura, 5_000)) {
                return;
            }
            long now = System.currentTimeMillis();
            List<Player> playersMap = this.player.zone.getNotBosses();
            for (int i = playersMap.size() - 1; i >= 0; i--) {
                Player pl = playersMap.get(i);
                if (pl != null && pl.nPoint != null && !pl.isBoss && !pl.isDie()
                        && !this.player.equals(pl) && Util.getDistance(this.player, pl) <= 200) {
                    boolean changed = false;
                    boolean refreshed = false;
                    if (damePct > 0 && damePct >= pl.nPoint.auraDameBuff) {
                        if (damePct > pl.nPoint.auraDameBuff) {
                            pl.nPoint.auraDameBuff = damePct;
                            changed = true;
                        }
                        refreshed = true;
                    }
                    if (hpKiPct > 0 && hpKiPct >= pl.nPoint.auraHpKiBuff) {
                        if (hpKiPct > pl.nPoint.auraHpKiBuff) {
                            pl.nPoint.auraHpKiBuff = hpKiPct;
                            changed = true;
                        }
                        refreshed = true;
                    }
                    if (refreshed) {
                        pl.nPoint.timeAuraBuff = now;
                    }
                    if (damePct > 0 && changed) {
                        Service.gI().chat(pl, textBuffSD[Util.nextInt(0, textBuffSD.length - 1)]);
                    }
                    if (changed) {
                        pl.nPoint.setBasePoint();
                        Service.gI().point(pl);
                    }
                }
            }
            this.lastTimeAura = now;
        } catch (Exception e) {
            LOG.warn("Error in updateAuraBuff for player {}", player.name, e);
        }
    }

    private void updateTanHinh() {
        try {
            if (this.player.nPoint != null && this.player.nPoint.isTanHinh
                    && Util.canDoWithTime(lastTimeTanHinh, 5_000)) {
                EffectSkillService.gI().setIsTanHinh(player, 1_500);
                this.lastTimeTanHinh = System.currentTimeMillis();
            }
        } catch (Exception e) {
            LOG.warn("Error in updateTanHinh for player {}", player.name, e);
        }
    }

    private void updateLamCham() {
        try {
            if (this.player.nPoint != null && this.player.nPoint.isLamCham
                    && Util.canDoWithTime(lastTimeLamCham, 10_000)) {
                List<Player> playersMap = this.player.zone.getNotBosses();
                for (int i = playersMap.size() - 1; i >= 0; i--) {
                    Player pl = playersMap.get(i);
                    if (pl != null && pl.nPoint != null && !this.player.equals(pl) && !pl.isBoss && !pl.isDie()
                            && Util.getDistance(this.player, pl) <= 200) {
                        Service.gI().chat(pl, "Nặng quá!");
                        EffectSkillService.gI().setIsLamCham(pl, 5_000);
                    }
                }
                this.lastTimeLamCham = System.currentTimeMillis();
            }
        } catch (Exception e) {
            LOG.warn("Error in updateLamCham for player {}", player.name, e);
        }
    }

    private void updateXChuong() {
        try {
            if (this.player.nPoint != null && this.player.nPoint.xChuong != 0
                    && Util.canDoWithTime(lastTimeXChuong, 60_000)) {
                this.isXChuong = true;
                this.lastTimeXChuong = System.currentTimeMillis();
            }
        } catch (Exception e) {
            LOG.warn("Error in updateXChuong for player {}", player.name, e);
        }
    }

    private void updateMaPhongBa() {
        try {
            if (this.player.effectSkill != null && this.player.effectSkill.isBinh
                    && this.player.effectSkill.playerUseMafuba != null
                    && Util.canDoWithTime(lastTimeMaPhongBa, 500)
                    && this.player.effectSkill.playerUseMafuba.playerSkill != null) {
                Skill mafuba = this.player.effectSkill.playerUseMafuba.playerSkill.getSkillbyId(Skill.MA_PHONG_BA);
                if (mafuba == null) {
                    return;
                }
                double param = mafuba.point * (this.player.effectSkill.typeBinh == 0 ? 1 : 2);
                long subHp = (long) (this.player.effectSkill.playerUseMafuba.nPoint.hpMax * param / 100);
                if (subHp >= this.player.nPoint.hp) {
                    subHp = Math.abs(this.player.nPoint.hp - 100);
                }
                PlayerService.gI().sendInfoHpMpMoney(this.player);
                Service.gI().Send_Info_NV(this.player);
                this.player.injured(this.player.effectSkill.playerUseMafuba, subHp, true, false);
                this.lastTimeMaPhongBa = System.currentTimeMillis();
            }
        } catch (Exception e) {
            LOG.warn("Error in updateMaPhongBa for player {}", player.name, e);
        }
    }

    // Giáp tập luyện: tích/giảm phút bằng ConstOption.USE_DURATION_MINUTES (ID 92)
    private void updateTrainArmor() {
        if (this.player.nPoint == null || this.player.inventory == null) {
            return;
        }
        if (Util.canDoWithTime(lastTimeAddTimeTrainArmor, 60_000) && !Util.canDoWithTime(lastTimeAttack, 30_000)) {
            if (this.player.nPoint.wearingTrainArmor && this.player.inventory.trainArmor != null
                    && this.player.inventory.trainArmor.itemOptions != null) {
                boolean foundOption = false;
                for (Item.ItemOption io : this.player.inventory.trainArmor.itemOptions) {
                    if (io != null && io.optionTemplate != null
                            && io.optionTemplate.id == ConstOption.USE_DURATION_MINUTES) {
                        foundOption = true;
                        if (io.param < 1000) {
                            io.param++;
                            InventoryService.gI().sendItemBody(player);
                        }
                        break;
                    }
                }
                if (!foundOption) {
                    this.player.inventory.trainArmor.itemOptions.add(
                            new Item.ItemOption(ConstOption.USE_DURATION_MINUTES, 1));
                    InventoryService.gI().sendItemBody(player);
                }
            }
            this.lastTimeAddTimeTrainArmor = System.currentTimeMillis();
        }
        if (Util.canDoWithTime(lastTimeSubTimeTrainArmor, 60_000)) {
            boolean bagChanged = false;
            if (this.player.inventory.itemsBag != null) {
                for (Item item : this.player.inventory.itemsBag) {
                    if (item != null && item.isNotNullItem() && ItemService.gI().isTrainArmor(item) && item.itemOptions != null) {
                        for (Item.ItemOption io : item.itemOptions) {
                            if (io != null && io.optionTemplate != null
                                    && io.optionTemplate.id == ConstOption.USE_DURATION_MINUTES && io.param > 0) {
                                io.param--;
                                bagChanged = true;
                            }
                        }
                    }
                }
            }
            if (this.player.inventory.itemsBox != null) {
                for (Item item : this.player.inventory.itemsBox) {
                    if (item != null && item.isNotNullItem() && ItemService.gI().isTrainArmor(item) && item.itemOptions != null) {
                        for (Item.ItemOption io : item.itemOptions) {
                            if (io != null && io.optionTemplate != null
                                    && io.optionTemplate.id == ConstOption.USE_DURATION_MINUTES && io.param > 0) {
                                io.param--;
                            }
                        }
                    }
                }
            }
            this.lastTimeSubTimeTrainArmor = System.currentTimeMillis();
            if (bagChanged) {
                InventoryService.gI().sendItemBags(player);
                Service.gI().point(this.player);
            }
        }
    }

    /**
     * {@link ConstOption#INVISIBLE_OUT_OF_COMBAT} (ID 59): Vô hình khi không đánh quái và boss.
     */
    private void updateVoHinh() {
        if (this.player.nPoint != null && this.player.nPoint.wearingVoHinh) {
            if (Util.canDoWithTime(lastTimeAttack, 5_000)) {
                isVoHinh = Util.canDoWithTime(lastTimeVoHinh, 5_000);
            } else {
                isVoHinh = false;
            }
        } else {
            isVoHinh = false;
        }
    }

    public void dispose() {
        this.player = null;
    }
}
