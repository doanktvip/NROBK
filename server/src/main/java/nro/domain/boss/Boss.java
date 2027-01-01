package nro.domain.boss;


import java.util.Map;
import org.slf4j.LoggerFactory;
import nro.domain.boss.manager.BrolyManager;
import nro.domain.boss.manager.LunarNewYearEventManager;
import nro.domain.boss.manager.GasDestroyManager;
import nro.domain.boss.manager.RedRibbonHQManager;
import nro.domain.boss.manager.SkillSummonedManager;
import nro.domain.boss.manager.TreasureUnderSeaManager;
import nro.domain.boss.manager.FinalBossManager;
import nro.domain.boss.manager.HalloweenEventManager;
import nro.domain.boss.manager.ChristmasEventManager;
import nro.domain.boss.manager.TrungThuEventManager;
import nro.domain.boss.manager.YardartManager;
import nro.domain.boss.manager.SnakeWayManager;
import nro.domain.boss.manager.HungVuongEventManager;
import nro.domain.boss.manager.OtherBossManager;
import nro.domain.boss.world.DeathBeam;
import nro.domain.boss.manager.BossManager;
import nro.app.GameScheduler;
import nro.app.Manager;
import nro.db.repository.common.BossRepository;
import nro.domain.item.DropRateResolver;
import nro.domain.world.map.ItemMap;
import nro.consts.ConstPlayer;
import nro.network.Message;
import java.util.List;
import nro.domain.world.map.Zone;
import nro.domain.world.mob.Mob;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.skill.Skill;
import nro.app.ServerNotify;
import nro.domain.world.map.MapService;
import nro.domain.player.PlayerService;
import nro.domain.common.Service;
import nro.domain.skill.SkillService;
import nro.domain.task.TaskService;
import nro.domain.world.map.ChangeMapService;
import nro.utils.Logger;
import nro.utils.SkillUtil;
import nro.utils.Util;
import java.io.IOException;

public class Boss extends Player implements IBoss {

    public int currentLevel = -1;
    private final BossData[] fallbackData;
    public BossData[] data;

    public BossStatus bossStatus;

    protected Zone lastZone;

    protected long lastTimeRest;
    protected int secondsRest;

    protected long lastTimeChatS;
    protected int timeChatS;
    protected byte indexChatS;

    protected long lastTimeChatE;
    protected int timeChatE;
    protected byte indexChatE;

    protected long lastTimeChatM;
    protected int timeChatM;

    protected long lastTimeTargetPlayer;
    protected int timeTargetPlayer;
    protected Player playerTarger;

    protected Boss parentBoss;
    public Boss[][] bossAppearTogether;

    public Zone zoneFinal = null;

    public Player playerReward;

    public int lv;

    public int error;

    public boolean prepareBom;

    public boolean isNotifyDisabled;
    public boolean isZone01SpawnDisabled;

    private DeathBeam[] deathBeams;

    public Boss(int id) throws Exception {
        this(id, BossRepository.requireBossData(id));
    }

    public Boss(int id, boolean isNotifyDisabled, boolean isZone01SpawnDisabled) throws Exception {
        this(id, isNotifyDisabled, isZone01SpawnDisabled, BossRepository.requireBossData(id));
    }

    public Boss(BossType bossType, int id) throws Exception {
        this(bossType, id, BossRepository.requireBossData(id));
    }

    public Boss(BossType bossType, int id, boolean isNotifyDisabled, boolean isZone01SpawnDisabled) throws Exception {
        this(bossType, id, isNotifyDisabled, isZone01SpawnDisabled, BossRepository.requireBossData(id));
    }

    public Boss(int id, boolean isNotifyDisabled, boolean isZone01SpawnDisabled, BossData... data) throws Exception {
        this(id, data);
        this.isNotifyDisabled = isNotifyDisabled;
        this.isZone01SpawnDisabled = isZone01SpawnDisabled;
    }

    public Boss(BossType bossType, int id, boolean isNotifyDisabled, boolean isZone01SpawnDisabled, BossData... data) throws Exception {
        this(bossType, id, data);
        this.isNotifyDisabled = isNotifyDisabled;
        this.isZone01SpawnDisabled = isZone01SpawnDisabled;
    }

    public Boss(int id, BossData... data) throws Exception {
        this.id = id;
        this.isBoss = true;
        if (data == null || data.length == 0) {
            throw new Exception("Dữ liệu boss không hợp lệ");
        }
        this.fallbackData = data.clone();
        this.data = resolveDbBossData(id, this.fallbackData);
        this.secondsRest = this.data[0].getSecondsRest();
        this.bossStatus = BossStatus.REST;
        BossManager.gI().addBoss(this);

        this.bossAppearTogether = new Boss[this.data.length][];
        for (int i = 0; i < this.bossAppearTogether.length; i++) {
            if (this.data[i].getBossesAppearTogether() != null) {
                this.bossAppearTogether[i] = new Boss[this.data[i].getBossesAppearTogether().length];
                for (int j = 0; j < this.data[i].getBossesAppearTogether().length; j++) {
                    Boss boss = BossManager.gI().createBoss(this.data[i].getBossesAppearTogether()[j]);
                    if (boss != null) {
                        boss.parentBoss = this;
                        boss.lv = j;
                        this.bossAppearTogether[i][j] = boss;
                    }
                }
            }
        }
    }

    public Boss(BossType bossType, int id, BossData... data) throws Exception {
        this.id = id;
        this.isBoss = true;
        if (data == null || data.length == 0) {
            throw new Exception("Dữ liệu boss không hợp lệ");
        }
        this.fallbackData = data.clone();
        this.data = resolveDbBossData(id, this.fallbackData);
        this.secondsRest = this.data[0].getSecondsRest();
        this.bossStatus = BossStatus.REST;
        switch (bossType) {
            case WORLD, MAIN_TASK, MINI, EVENT, EVENT_CHUNHAT ->
                BossManager.gI().addBoss(this);
            case YARDART ->
                YardartManager.gI().addBoss(this);
            case MABU_12H, MABU_2H ->
                FinalBossManager.gI().addBoss(this);
            case SKILL_SUMMONED ->
                SkillSummonedManager.gI().addBoss(this);
            case BROLY ->
                BrolyManager.gI().addBoss(this);
            case DHVT, VO_DAI_BHM, THAP_KARIN ->
                OtherBossManager.gI().addBoss(this);
            case DOANH_TRAI ->
                RedRibbonHQManager.gI().addBoss(this);
            case BDKB ->
                TreasureUnderSeaManager.gI().addBoss(this);
            case CON_DUONG_RAN_DOC ->
                SnakeWayManager.gI().addBoss(this);
            case KHI_GAS ->
                GasDestroyManager.gI().addBoss(this);
            case EVENT_TRUNGTHU ->
                TrungThuEventManager.gI().addBoss(this);
            case EVENT_HALLOWEEN ->
                HalloweenEventManager.gI().addBoss(this);
            case EVENT_HUNGVUONG ->
                HungVuongEventManager.gI().addBoss(this);
            case EVENT_NOEL ->
                ChristmasEventManager.gI().addBoss(this);
            case EVENT_TET ->
                LunarNewYearEventManager.gI().addBoss(this);
        }

        this.bossAppearTogether = new Boss[this.data.length][];
        for (int i = 0; i < this.bossAppearTogether.length; i++) {
            if (this.data[i].getBossesAppearTogether() != null) {
                this.bossAppearTogether[i] = new Boss[this.data[i].getBossesAppearTogether().length];
                for (int j = 0; j < this.data[i].getBossesAppearTogether().length; j++) {
                    Boss boss = BossManager.gI().createBoss(this.data[i].getBossesAppearTogether()[j]);
                    if (boss != null) {
                        boss.parentBoss = this;
                        this.bossAppearTogether[i][j] = boss;
                    }
                }
            }
        }
    }

    @Override
    public void initBase() {
        BossData data = this.data[this.currentLevel];
        this.name = String.format(data.getName(), Util.nextInt(0, 100));
        this.gender = data.getGender();
        this.nPoint.mpg = 31_07_2002;
        this.nPoint.dameg = data.getDame();
        this.nPoint.hpg = data.getHp()[Util.nextInt(0, data.getHp().length - 1)];
        this.nPoint.hp = nPoint.hpg;
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) this.id);
        if (meta != null && meta.defense() > 0) {
            this.nPoint.defg = meta.defense();
        }
        this.nPoint.calPoint();
        this.initSkill();
        this.resetBase();
    }

    protected void initSkill() {
        for (Skill skill : this.playerSkill.skills) {
            skill.dispose();
        }
        this.playerSkill.skills.clear();
        this.playerSkill.skillSelect = null;
        int[][] skillTemps = data[this.currentLevel].getSkillTemp();
        for (int[] skillTemp : skillTemps) {
            if (skillTemp == null || skillTemp.length < 2) {
                continue;
            }
            Skill skill = SkillUtil.createSkill(skillTemp[0], skillTemp[1]);
            if (skill == null) {
                continue;
            }
            if (skillTemp.length >= 3) {
                skill.coolDown = skillTemp[2];
            }
            this.playerSkill.skills.add(skill);
        }
    }

    protected void resetBase() {
        this.lastTimeChatS = 0;
        this.lastTimeChatE = 0;
        this.timeChatS = 0;
        this.timeChatE = 0;
        this.indexChatS = 0;
        this.indexChatE = 0;
    }

    //.outfit.
    @Override
    public short getHead() {
        if (effectSkill != null && effectSkill.isBinh) {
            return idOutfitMafuba[effectSkill.typeBinh][0];
        }
        if (effectSkill != null && effectSkill.isMonkey) {
            return (short) ConstPlayer.HEADMONKEY[effectSkill.levelMonkey - 1];
        }
        return this.data[this.currentLevel].getOutfit()[0];
    }

    @Override
    public short getBody() {
        if (effectSkill != null && effectSkill.isBinh) {
            return idOutfitMafuba[effectSkill.typeBinh][1];
        }
        if (effectSkill != null && effectSkill.isMonkey) {
            return 193;
        }
        return this.data[this.currentLevel].getOutfit()[1];
    }

    @Override
    public short getLeg() {
        if (effectSkill != null && effectSkill.isBinh) {
            return idOutfitMafuba[effectSkill.typeBinh][2];
        }
        if (effectSkill != null && effectSkill.isMonkey) {
            return 194;
        }
        return this.data[this.currentLevel].getOutfit()[2];

    }

    @Override
    public short getFlagBag() {
        return this.data[this.currentLevel].getOutfit()[3];
    }

    @Override
    public byte getAura() {
        return (byte) this.data[this.currentLevel].getOutfit()[4];
    }

    @Override
    public byte getEffFront() {
        return (byte) this.data[this.currentLevel].getOutfit()[5];
    }

    public Zone getMapJoin() {
        int[] mapJoin = this.data[this.currentLevel].getMapJoin();
        if (mapJoin == null || mapJoin.length == 0) {
            return null;
        }
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) this.id);
        byte spawnMode = meta != null ? meta.zoneSpawnMode() : (this.isZone01SpawnDisabled ? (byte) 1 : (byte) 2);
        int startIdx = Util.nextInt(0, mapJoin.length - 1);
        for (int i = 0; i < mapJoin.length; i++) {
            int mapId = mapJoin[(startIdx + i) % mapJoin.length];
            Zone zone = MapService.gI().getZoneForBossSpawn(mapId, spawnMode);
            if (zone != null) {
                return zone;
            }
        }
        return null;
    }

    @Override
    public void changeStatus(BossStatus status) {
        this.bossStatus = status;
    }

    @Override
    public Player getPlayerAttack() {
        if (this.zone == null) {
            return null;
        }
        if (this.playerTarger != null && (this.playerTarger.isDie() || !this.zone.equals(this.playerTarger.zone))) {
            this.playerTarger = null;
        }
        if (this.playerTarger == null || Util.canDoWithTime(this.lastTimeTargetPlayer, this.timeTargetPlayer)) {
            this.playerTarger = this.zone.getRandomPlayerInMap();
            this.lastTimeTargetPlayer = System.currentTimeMillis();
            this.timeTargetPlayer = Util.nextInt(5000, 7000);
        }
        if (this.playerTarger != null && this.playerTarger.isPet && ((Pet) this.playerTarger).master != null && ((Pet) this.playerTarger).master.equals(this)) {
            this.playerTarger = null;
        }
        return this.playerTarger;
    }

    @Override
    public void changeToTypePK() {
        PlayerService.gI().changeAndSendTypePK(this, ConstPlayer.PK_ALL);
    }

    @Override
    public void changeToTypeNonPK() {
        PlayerService.gI().changeAndSendTypePK(this, ConstPlayer.NON_PK);
    }

    @Override
    public void updateInfo() {
        super.update();
    }

    @Override
    public void update() {
        if (prepareBom) {
            return;
        }
        super.update();
        this.nPoint.mp = this.nPoint.mpg;
        if (this.effectSkill == null || this.effectSkill.isHaveEffectSkill() || (this.newSkill != null && this.newSkill.isStartSkillSpecial)) {
            return;
        }
        switch (this.bossStatus) {
            case CHAT_S, AFK, ACTIVE ->
                this.autoLeaveMap();
        }
        switch (this.bossStatus) {
            case REST ->
                this.rest();
            case RESPAWN -> {
                this.respawn();
                this.changeStatus(BossStatus.JOIN_MAP);
            }
            case JOIN_MAP ->
                this.joinMap();
            case CHAT_S -> {
                if (chatS()) {
                    this.doneChatS();
                    this.lastTimeChatM = System.currentTimeMillis();
                    this.timeChatM = 5000;
                    if (this.bossStatus != BossStatus.AFK) {
                        this.changeStatus(BossStatus.ACTIVE);
                    }
                }
            }
            case AFK ->
                this.afk();
            case ACTIVE -> {
                this.chatM();
                if (this.effectSkill.isCharging && !Util.isTrue(1, 20) || this.effectSkill.useTroi) {
                    return;
                }
                this.active();
            }
            case DIE ->
                this.changeStatus(BossStatus.CHAT_E);
            case CHAT_E -> {
                if (chatE()) {
                    this.doneChatE();
                    this.changeStatus(BossStatus.LEAVE_MAP);
                }
            }
            case LEAVE_MAP ->
                this.leaveMap();
        }
    }

    @Override
    public void rest() {
        int nextLevel = this.currentLevel + 1;
        if (nextLevel >= this.data.length) {
            nextLevel = 0;
        }
        if (this.data[nextLevel].getTypeAppear() == AppearType.DEFAULT_APPEAR
                && Util.canDoWithTime(lastTimeRest, secondsRest * 1000)) {
            this.changeStatus(BossStatus.RESPAWN);
        }
    }

    @Override
    public void afk() {

    }

    @Override
    public void respawn() {
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) this.id);
        if (meta != null && !meta.active()) {
            this.changeStatus(BossStatus.LEAVE_MAP);
            BossManager.gI().removeBoss(this);
            BrolyManager.gI().removeBoss(this);
            return;
        }
        this.currentLevel++;
        if (this.currentLevel >= this.data.length) {
            this.currentLevel = 0;
        }
        if (this.currentLevel == 0) {
            refreshBossDataFromDb();
        }
        this.initBase();
        this.changeToTypeNonPK();
    }

    /**
     * Nạp lại toàn bộ các phase của boss từ {@link Manager#BOSS_TEMPLATES} trước khi hồi sinh
     * để hỗ trợ hot-reload (/api/admin/reload/bosses) mà không cần khởi động lại server.
     */
    public void refreshBossDataFromDb() {
        BossData[] refreshed = resolveDbBossData((int) this.id, this.fallbackData);
        if (refreshed != null && refreshed.length > 0) {
            this.data = refreshed;
            this.secondsRest = this.data[0].getSecondsRest();
            if (this.currentLevel >= this.data.length) {
                this.currentLevel = 0;
            }
        }
    }

    @Override
    public void joinMap() {
        if (zoneFinal != null) {
            joinMapByZone(zoneFinal);
            this.notifyJoinMap();
            this.changeStatus(BossStatus.CHAT_S);
            this.wakeupAnotherBossWhenAppear();
            return;
        }
        if (this.zone == null) {
            if (this.parentBoss != null) {
                this.zone = parentBoss.zone;
            } else if (this.lastZone == null) {
                this.zone = getMapJoin();
            } else {
                this.zone = this.lastZone;
            }
        }
        if (this.zone == null) {
            this.zone = getMapJoin();
        }
        if (this.zone != null) {
            try {
                if (this.currentLevel == 0) {
                    if (this.parentBoss == null) {
                        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) this.id);
                        byte spawnMode = meta != null ? meta.zoneSpawnMode() : (this.isZone01SpawnDisabled ? (byte) 1 : (byte) 2);
                        int zoneCount = this.zone.map.zones.size();
                        if (zoneCount > 0) {
                            int minZone = (spawnMode == 1 && zoneCount > 2) ? 2 : 0;
                            int maxZoneExclusive = (spawnMode == 0) ? Math.min(2, zoneCount) : zoneCount;
                            int zoneid = this.zone.zoneId;
                            if (zoneid < minZone || zoneid >= maxZoneExclusive) {
                                zoneid = Util.nextInt(minZone, maxZoneExclusive - 1);
                            }
                            int checked = 0;
                            int range = maxZoneExclusive - minZone;
                            while (checked < range && !this.zone.map.zones.get(zoneid).getBosses().isEmpty()) {
                                zoneid = minZone + ((zoneid - minZone + 1) % range);
                                checked++;
                            }
                            if (checked < range) {
                                this.zone = this.zone.map.zones.get(zoneid);
                            } else if (spawnMode == 1 && zoneCount > 2) {
                                this.changeStatus(BossStatus.REST);
                                this.zone = null;
                                this.lastZone = null;
                                return;
                            } else {
                                this.zone = this.zone.map.zones.get(minZone);
                            }
                        }
                        int x = this.zone.map.mapWidth > 100 ? Util.nextInt(100, this.zone.map.mapWidth - 100) : Util.nextInt(100);
                        int y = this.zone.map.yPhysicInTop(x, 100);
                        ChangeMapService.gI().changeMap(this, this.zone, x, y);
                    } else {
                        int x = this.parentBoss.location.x - (this.lv + 1) * 30;
                        int y = this.zone.map.yPhysicInTop(x, 100);
                        ChangeMapService.gI().changeMap(this, this.zone, x, y);
                    }
                    this.wakeupAnotherBossWhenAppear();
                } else {
                    ChangeMapService.gI().changeMap(this, this.zone, this.location.x, this.location.y);
                }
                Service.gI().sendFlagBag(this);
                this.notifyJoinMap();
                this.changeStatus(BossStatus.CHAT_S);
            } catch (Exception e) {
                this.changeStatus(BossStatus.REST);
                if (error < 5) {
                    Logger.error("Lỗi : " + e + "\n");
                    error++;
                }
            }
        } else {
            this.changeStatus(BossStatus.RESPAWN);
        }
    }

    public void joinMapByZone(Zone zone) {
        if (zone != null) {
            this.zone = zone;
            int x = this.zone.map.mapWidth > 100 ? Util.nextInt(100, this.zone.map.mapWidth - 100) : Util.nextInt(100);
            int y = this.zone.map.yPhysicInTop(x, 100);
            ChangeMapService.gI().changeMap(this, this.zone, x, y);
        }
    }

    protected void notifyJoinMap() {
        if (canSendNotify()) {
            ServerNotify.gI().notify("BOSS " + this.name + " vừa xuất hiện tại " + this.zone.map.mapName);
        }
    }

    protected boolean canSendNotify() {
        if (this.isNotifyDisabled || this.zone == null || this.zone.map == null) {
            return false;
        }
        int mapId = this.zone.map.mapId;
        if (mapId == 140
                || mapId == 111
                || MapService.gI().isMapPhoBan(mapId)
                || MapService.gI().isMapMaBu(mapId)
                || MapService.gI().isMapBlackBallWar(mapId)) {
            return false;
        }
        if ((int) this.id == BossID.SUPER_BROLY) {
            return true;
        }
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) this.id);
        if (meta == null) {
            return false;
        }
        String group = meta.bossGroup();
        return "MAIN_TASK".equals(group) || "WORLD".equals(group);
    }

    @Override
    public boolean chatS() {
        if (Util.canDoWithTime(lastTimeChatS, timeChatS)) {
            if (this.indexChatS == this.data[this.currentLevel].getTextS().length) {
                return true;
            }
            String textChat = this.data[this.currentLevel].getTextS()[this.indexChatS];
            int prefix = Integer.parseInt(textChat.substring(1, textChat.lastIndexOf("|")));
            textChat = textChat.substring(textChat.lastIndexOf("|") + 1);
            if (!this.chat(prefix, textChat)) {
                return false;
            }
            this.lastTimeChatS = System.currentTimeMillis();
            this.timeChatS = textChat.length() * 100;
            if (this.timeChatS > 2000) {
                this.timeChatS = 2000;
            }
            this.indexChatS++;
        }
        return false;
    }

    @Override
    public void doneChatS() {

    }

    @Override
    public void chatM() {
        if (this.typePk == ConstPlayer.NON_PK) {
            return;
        }
        if (this.data[this.currentLevel].getTextM().length == 0) {
            return;
        }
        if (!Util.canDoWithTime(this.lastTimeChatM, this.timeChatM)) {
            return;
        }
        String textChat = this.data[this.currentLevel].getTextM()[Util.nextInt(0, this.data[this.currentLevel].getTextM().length - 1)];
        int prefix = Integer.parseInt(textChat.substring(1, textChat.lastIndexOf("|")));
        textChat = textChat.substring(textChat.lastIndexOf("|") + 1);
        this.chat(prefix, textChat);
        this.lastTimeChatM = System.currentTimeMillis();
        this.timeChatM = Util.nextInt(3000, 20000);
    }

    @Override
    public void active() {
        if (this.typePk == ConstPlayer.NON_PK) {
            this.changeToTypePK();
        }
        this.attack();
    }

    protected long lastTimeAttack;

    @Override
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100) && this.typePk == ConstPlayer.PK_ALL) {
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
                LoggerFactory.getLogger(Boss.class).error("Unhandled exception", ex);
            }
        }
    }

    @Override
    public void checkPlayerDie(Player player) {
        if (player.isDie()) {

        }
    }

    protected int getRangeCanAttackWithSkillSelect() {
        int skillId = this.playerSkill.skillSelect.template.id;
        if (skillId == Skill.KAMEJOKO || skillId == Skill.MASENKO || skillId == Skill.ANTOMIC) {
            return Skill.RANGE_ATTACK_CHIEU_CHUONG;
        } else if (skillId == Skill.DRAGON || skillId == Skill.DEMON || skillId == Skill.GALICK || skillId == Skill.LIEN_HOAN || skillId == Skill.KAIOKEN) {
            return Skill.RANGE_ATTACK_CHIEU_DAM;
        }
        return 500;
    }

    protected Skill selectReadySkill() {
        List<Skill> skills = this.playerSkill.skills;
        int size = skills.size();
        if (size == 0) {
            return null;
        }
        int start = Util.nextInt(0, size - 1);
        Skill normalFallback = null;
        for (int i = 0; i < size; i++) {
            Skill candidate = skills.get((start + i) % size);
            if (candidate == null || candidate.template == null) {
                continue;
            }
            if (!Skill.isBossOnlySkill(candidate.template.id)) {
                if (Util.canDoWithTime(candidate.lastTimeUseThisSkill, candidate.coolDown)) {
                    return candidate;
                }
                if (normalFallback == null) {
                    normalFallback = candidate;
                }
            } else if (Util.canDoWithTime(candidate.lastTimeUseThisSkill, candidate.coolDown)) {
                return candidate;
            }
        }
        return normalFallback != null ? normalFallback : skills.get(start);
    }

    public void triggerDeathBeam() {
        if (this.zone == null || this.isDie()) {
            return;
        }
        if (this.deathBeams == null) {
            int[] beamIds = {
                BossID.DEATH_BEAM_1, BossID.DEATH_BEAM_2, BossID.DEATH_BEAM_3,
                BossID.DEATH_BEAM_4, BossID.DEATH_BEAM_5
            };
            DeathBeam[] beams = new DeathBeam[beamIds.length];
            for (int i = 0; i < beamIds.length; i++) {
                try {
                    beams[i] = new DeathBeam(beamIds[i], this);
                } catch (Exception ex) {
                    LoggerFactory.getLogger(Boss.class).warn("Failed to initialize DeathBeam {}", beamIds[i], ex);
                }
            }
            this.deathBeams = beams;
        }
        for (DeathBeam beam : this.deathBeams) {
            if (beam != null && beam.bossStatus == BossStatus.REST) {
                beam.parentBoss = this;
                beam.playerUseSkill = this;
                beam.changeStatus(BossStatus.RESPAWN);
            }
        }
    }

    public void cleanupDeathBeams() {
        if (this.deathBeams == null) {
            return;
        }
        for (DeathBeam beam : this.deathBeams) {
            if (beam != null && beam.bossStatus != BossStatus.REST) {
                beam.leaveMap();
            }
        }
    }

    public DeathBeam[] getDeathBeams() {
        return this.deathBeams;
    }

    static boolean shouldNotifyGlobalKill(Player plKill, Zone zone) {
        return plKill != null
                && zone != null
                && zone.map != null
                && zone.map.mapId != 140
                && !MapService.gI().isMapMaBu(zone.map.mapId)
                && !MapService.gI().isMapMabu2H(zone.map.mapId)
                && !MapService.gI().isMapDoanhTrai(zone.map.mapId)
                && !MapService.gI().isMapBanDoKhoBau(zone.map.mapId);
    }

    @Override
    public void die(Player plKill) {
        cleanupDeathBeams();
        handleBossRewards(plKill);
        if (shouldNotifyGlobalKill(plKill, this.zone)) {
            ServerNotify.gI().notify(plKill.name + ": Đã tiêu diệt được " + this.name + " mọi người đều ngưỡng mộ.");
        }
        this.changeStatus(BossStatus.DIE);
    }

    /**
     * Điều phối phần thưởng khi Boss bị tiêu diệt theo cơ chế DB-First:
     * - Luôn cập nhật nhiệm vụ giết boss 1 lần duy nhất.
     * - Nếu boss_drop_template có cấu hình cho bossId này -> chỉ roll drop từ DB + chạy hook phi-drop {@link #onBossKilled(Player)}.
     * - Nếu DB chưa có cấu hình -> fallback về {@link #reward(Player)} của subclass.
     */
    protected final void handleBossRewards(Player plKill) {
        if (plKill == null || plKill.isBot) {
            return;
        }
        TaskService.gI().checkDoneTaskKillBoss(plKill, this);
        TaskService.gI().checkDoneSideTaskKillBoss(plKill);
        TaskService.gI().checkDoneClanTaskKillBoss(plKill);
        recordKolKillBoss(plKill);
        boolean handledByDb = dropFromDbTemplates(plKill);
        if (handledByDb) {
            onBossKilled(plKill);
        } else {
            reward(plKill);
        }
    }

    protected void recordKolKillBoss(Player plKill) {
        if (plKill == null || plKill.kolTask == null) {
            return;
        }
        plKill.kolTask.onObjectiveProgress(
                "KILL_BOSS",
                Map.of("boss_group", resolveKolBossGroup(), "boss_id", (int) this.id),
                1
        );
    }

    protected String resolveKolBossGroup() {
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) this.id);
        if (meta != null && meta.bossGroup() != null && !meta.bossGroup().isBlank()) {
            return meta.bossGroup();
        }
        String pkg = this.getClass().getPackageName().toLowerCase();
        if (pkg.contains("event")) {
            return "EVENT";
        }
        if (pkg.contains("training")) {
            return "THAP_KARIN";
        }
        if (pkg.contains("yardart")) {
            return "YARDART";
        }
        if (pkg.contains("dhvt") || pkg.contains("tournament") || pkg.contains("sieu_hang")) {
            return "DHVT";
        }
        if (pkg.contains("doanh_trai") || pkg.contains("red_ribbon")) {
            return "DOANH_TRAI";
        }
        if (pkg.contains("bdkb") || pkg.contains("treasure")) {
            return "BDKB";
        }
        if (pkg.contains("cdrd") || pkg.contains("snake")) {
            return "CON_DUONG_RAN_DOC";
        }
        if (pkg.contains("gas") || pkg.contains("khi_gas")) {
            return "KHI_GAS";
        }
        return "WORLD";
    }

    /**
     * Hook phi-drop (mở cửa phó bản, cộng điểm sự kiện/Mabu, tạo đệ tử...) chạy khi drop đã được xử lý từ DB.
     */
    protected void onBossKilled(Player plKill) {
    }

    protected boolean dropFromDbTemplates(Player plKill) {
        if (plKill == null || this.zone == null || Manager.BOSS_DROP_TEMPLATES.isEmpty()) {
            return false;
        }
        List<BossRepository.BossDropTemplate> templates = Manager.BOSS_DROP_TEMPLATES.get((int) this.id);
        if (templates == null || templates.isEmpty()) {
            return false;
        }
        List<DropRateResolver.RolledDrop> drops = DropRateResolver.resolveBossDrops(templates, Math::random);
        for (DropRateResolver.RolledDrop drop : drops) {
            if (drop.itemId() == null) {
                continue;
            }
            for (int c = 0; c < drop.dropCount(); c++) {
                int offsetX = this.location.x + Util.nextInt(-30, 30);
                ItemMap itemMap = new ItemMap(
                        this.zone,
                        drop.itemId(),
                        (int) Math.min(drop.quantity(), Integer.MAX_VALUE),
                        offsetX,
                        this.zone.map.yPhysicInTop(offsetX, this.location.y - 24),
                        drop.ownerOnly() ? plKill.id : -1
                );
                itemMap.options.addAll(drop.options());
                Service.gI().dropItemMap(this.zone, itemMap);
            }
        }
        return true;
    }

    public static BossData[] resolveDbBossData(int bossId, BossData[] fallback) {
        List<BossData> dbPhases = Manager.BOSS_TEMPLATES.get(bossId);
        if (dbPhases == null || dbPhases.isEmpty()) {
            return fallback;
        }
        if (fallback == null || fallback.length == 0) {
            return dbPhases.toArray(BossData[]::new);
        }
        int len = Math.max(fallback.length, dbPhases.size());
        BossData[] merged = new BossData[len];
        for (int i = 0; i < len; i++) {
            BossData fb = i < fallback.length ? fallback[i] : null;
            BossData db = i < dbPhases.size() ? dbPhases.get(i) : null;
            if (db != null) {
                if (fb != null && (db.getMapJoin() == null || db.getMapJoin().length == 0)
                        && fb.getMapJoin() != null && fb.getMapJoin().length > 0) {
                    merged[i] = db.toBuilder().mapJoin(fb.getMapJoin()).build();
                } else {
                    merged[i] = db;
                }
            } else {
                merged[i] = fb;
            }
        }
        return merged;
    }

    @Override
    public void reward(Player plKill) {
    }

    @Override
    public boolean chatE() {
        if (Util.canDoWithTime(lastTimeChatE, timeChatE)) {
            if (this.indexChatE == this.data[this.currentLevel].getTextE().length) {
                return true;
            }
            String textChat = this.data[this.currentLevel].getTextE()[this.indexChatE];
            int prefix = Integer.parseInt(textChat.substring(1, textChat.lastIndexOf("|")));
            textChat = textChat.substring(textChat.lastIndexOf("|") + 1);
            if (!this.chat(prefix, textChat)) {
                return false;
            }
            this.lastTimeChatE = System.currentTimeMillis();
            this.timeChatE = textChat.length() * 100;
            if (this.timeChatE > 2000) {
                this.timeChatE = 2000;
            }
            this.indexChatE++;
        }
        return false;
    }

    @Override
    public void doneChatE() {

    }

    @Override
    public void leaveMap() {
        cleanupDeathBeams();
        if (this.currentLevel < this.data.length - 1) {
            this.lastZone = this.zone;
            this.changeStatus(BossStatus.RESPAWN);
        } else {
            ChangeMapService.gI().exitMap(this);
            this.lastZone = null;
            this.lastTimeRest = System.currentTimeMillis();
            this.changeStatus(BossStatus.REST);
        }
        this.wakeupAnotherBossWhenDisappear();
    }

    public static long computeDbBossDamage(long damage, long hpMax, boolean piercing, BossRepository.BossTemplateMeta meta) {
        if (meta == null || damage <= 0) {
            return damage;
        }
        byte takenType = meta.damageTakenType();
        if (takenType == 3) {
            return 0L;
        }
        if (!piercing && meta.defense() > 0 && takenType != 2) {
            damage = Math.max(1L, damage - meta.defense());
        }
        if (meta.damageReductionPct() > 0 && takenType != 2) {
            int pct = Math.min(meta.damageReductionPct(), 95);
            damage = Math.max(1L, damage * (100L - pct) / 100L);
        }
        if (takenType == 1 && meta.damageCapPct() > 0 && hpMax > 0) {
            long cap = Math.max(1L, (long) (hpMax * (meta.damageCapPct() / 100.0)));
            if (damage > cap) {
                damage = cap;
            }
        } else if (takenType == 2 && meta.damageCapPct() > 0 && hpMax > 0) {
            damage = Math.max(1L, (long) (hpMax * (meta.damageCapPct() / 100.0)));
        }
        return damage;
    }

    protected long applyDbDamageMeta(long damage, boolean piercing) {
        if (this.isDie() || damage <= 0) {
            return damage;
        }
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) this.id);
        if (meta == null) {
            return damage;
        }
        if (!piercing && meta.dodgeRate() > 0 && Util.isTrue(Math.min(meta.dodgeRate(), 80), 100)) {
            if (this.zone != null) {
                this.chat("Xí hụt");
            }
            return 0L;
        }
        long hpMax = this.nPoint != null ? this.nPoint.hpMax : 0L;
        return computeDbBossDamage(damage, hpMax, piercing, meta);
    }

    protected boolean hasDbDamageCapOverride() {
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) this.id);
        return meta != null && meta.damageTakenType() != 0;
    }

    @Override
    public synchronized long injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (damage > 0) {
                damage = applyDbDamageMeta(damage, piercing);
                if (damage <= 0) {
                    return 0;
                }
            }
            if (!piercing && Util.isTrue(this.nPoint.tlNeDon, 1000)) {
                this.chat("Xí hụt");
                return 0;
            }

            if (plAtt != null && plAtt.idNRNM != -1) {
                return 1;
            }
            this.nPoint.subHP(damage);

            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }

            return damage;
        } else {
            return 0;
        }
    }

    @Override
    public void moveToPlayer(Player pl) {
        if (pl.location != null) {
            moveTo(pl.location.x, pl.location.y);
        }
    }

    @Override
    public void moveTo(int x, int y) {
        byte dir = (byte) (this.location.x - x < 0 ? 1 : -1);
        byte move = (byte) Util.nextInt(40, 60);
        PlayerService.gI().playerMove(this, this.location.x + (dir == 1 ? move : -move), y + (Util.isTrue(3, 10) ? -50 : 0));
    }

    public void chat(String text) {
        Service.gI().chat(this, text);
    }

    protected boolean chat(int prefix, String textChat) {
        if (prefix == -1) {
            this.chat(textChat);
        } else if (prefix == -2) {
            if (this.zone != null) {
                Player plMap = this.zone.getRandomPlayerInMap();
                if (plMap != null && !plMap.isDie() && Util.getDistance(this, plMap) <= 600) {
                    Service.gI().chat(plMap, textChat);
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else if (prefix == -3) {
            if (this.parentBoss != null && !this.parentBoss.isDie()) {
                this.parentBoss.chat(textChat);
            }
        } else if (prefix >= 0) {
            if (this.bossAppearTogether != null && this.bossAppearTogether[this.currentLevel] != null
                    && prefix < this.bossAppearTogether[this.currentLevel].length) {
                Boss boss = this.bossAppearTogether[this.currentLevel][prefix];
                if (boss != null && !boss.isDie()) {
                    boss.chat(textChat);
                }
            } else if (this.parentBoss != null && this.parentBoss.bossAppearTogether != null
                    && this.parentBoss.bossAppearTogether[this.parentBoss.currentLevel] != null
                    && prefix < this.parentBoss.bossAppearTogether[this.parentBoss.currentLevel].length) {
                Boss boss = this.parentBoss.bossAppearTogether[this.parentBoss.currentLevel][prefix];
                if (boss != null && !boss.isDie()) {
                    boss.chat(textChat);
                }
            }
        }
        return true;
    }

    @Override
    public void wakeupAnotherBossWhenAppear() {
        if (this.bossAppearTogether == null || this.bossAppearTogether[this.currentLevel] == null) {
            return;
        }
        for (Boss boss : this.bossAppearTogether[this.currentLevel]) {
            if (boss == null || boss.data == null || boss.data.length == 0) {
                continue;
            }
            int nextLevelBoss = boss.currentLevel + 1;
            if (nextLevelBoss >= boss.data.length) {
                nextLevelBoss = 0;
            }
            if (boss.data[nextLevelBoss].getTypeAppear() == AppearType.CALL_BY_ANOTHER) {
                if (boss.zone != null) {
                    boss.leaveMap();
                }
            }
            if (boss.data[nextLevelBoss].getTypeAppear() == AppearType.APPEAR_WITH_ANOTHER) {
                if (boss.zone != null) {
                    boss.leaveMap();
                }
                boss.changeStatus(BossStatus.RESPAWN);
            }
        }
    }

    @Override
    public void wakeupAnotherBossWhenDisappear() {
    }

    @Override
    public void autoLeaveMap() {

    }

    public void leaveMapNew() {
        if (this.data != null) {
            this.currentLevel = this.data.length;
        }
        this.changeStatus(BossStatus.LEAVE_MAP);
    }

    @Override
    public void setBom(Player plAtt) {
        if (prepareBom) {
            return;
        }
        prepareBom = true;
        this.nPoint.hp = 1;
        // gồng tự sát
        Service.gI().chat(Boss.this, "Rồi, rồi, mày xong rồi!");
        try {
            Message msg = new Message(-45);
            msg.writer().writeByte(7);
            msg.writer().writeInt((int) Boss.this.id);
            msg.writer().writeShort(104);
            msg.writer().writeShort(2000);
            Service.gI().sendMessAllPlayerInMap(Boss.this, msg);
            msg.cleanup();
        } catch (IOException e) {
            LoggerFactory.getLogger(Boss.class).error("Unhandled exception sending self-destruct packet", e);
        }

        GameScheduler.schedule("boss-bom-" + this.id, () -> {
            try {
                Zone currentZone = Boss.this.zone;
                if (Boss.this.isDie() || currentZone == null || currentZone.map == null) {
                    return;
                }
                setDie(Boss.this);
                die(plAtt);
                long dame = Boss.this.nPoint.hpMax;
                for (int i = currentZone.mobs.size() - 1; i >= 0; i--) {
                    Mob mob = currentZone.mobs.get(i);
                    if (mob != null && !mob.isDie()) {
                        mob.injured(Boss.this, dame, true);
                    }
                }
                if (!MapService.gI().isMapOffline(currentZone.map.mapId)) {
                    List<Player> playersMap = currentZone.getNotBosses();
                    for (int i = playersMap.size() - 1; i >= 0; i--) {
                        Player pl = playersMap.get(i);
                        if (pl != null && !pl.isDie() && !Boss.this.equals(pl)) {
                            pl.injured(Boss.this, dame, false, false);
                            PlayerService.gI().sendInfoHpMpMoney(pl);
                            Service.gI().Send_Info_NV(pl);
                        }
                    }
                }
            } catch (Exception e) {
                LoggerFactory.getLogger(Boss.class).error("Unhandled exception in scheduled boss-bom for boss {}", Boss.this.id, e);
            } finally {
                prepareBom = false;
            }
        }, 2500L);
    }

}
