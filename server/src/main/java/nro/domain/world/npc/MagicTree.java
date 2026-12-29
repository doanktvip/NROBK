package nro.domain.world.npc;

import nro.consts.ConstNpc;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.player.PlayerService;
import nro.domain.task.MainTaskService;
import nro.domain.world.npc.MagicTreeConfig.LevelSpec;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;

/**
 * Trạng thái và nghiệp vụ Cây Đậu Thần gắn trên từng {@link Player}.
 * Dữ liệu cấu hình tĩnh 11 cấp được quản lý tập trung tại {@link MagicTreeConfig}.
 */
public class MagicTree {

    public static final byte MAX_LEVEL = MagicTreeConfig.MAX_LEVEL;
    public static final short[] PEA_TEMP = MagicTreeConfig.PEA_TEMP;

    private Player player;

    public byte level;
    public int currPeas;
    public boolean isUpgrade;
    public long lastTimeHarvest;
    public long lastTimeUpgrade;

    public MagicTree(Player player, byte level, byte currPeas, long lastTimeHarvest, boolean isUpgrade, long lastTimeUpgrade) {
        this.player = player;
        this.level = clampLevel(level);
        this.currPeas = Math.max(0, currPeas);
        if (this.currPeas > this.getMaxPea()) {
            this.currPeas = this.getMaxPea();
        }
        this.isUpgrade = isUpgrade && this.level < MAX_LEVEL;
        this.lastTimeHarvest = lastTimeHarvest;
        this.lastTimeUpgrade = lastTimeUpgrade;
    }

    public static byte clampLevel(int rawLevel) {
        return MagicTreeConfig.clampLevel(rawLevel);
    }

    public static void invalidateIconCache() {
        MagicTreeConfig.invalidateIconCache();
    }

    public static short resolveTreeIconId(byte gender, byte level) {
        return MagicTreeConfig.resolveTreeIconId(gender, level);
    }

    public static int getPeaLevel(int itemTemplateId) {
        return MagicTreeConfig.getPeaLevel(itemTemplateId);
    }

    public static boolean isPeaItem(Item item) {
        return MagicTreeConfig.isPeaItem(item);
    }

    public static long getUpgradeGoldCost(byte level) {
        byte lvl = clampLevel(level);
        return lvl >= MAX_LEVEL ? 0L : MagicTreeConfig.spec(lvl).gold();
    }

    public static int getUpgradeGemCost(byte level) {
        byte lvl = clampLevel(level);
        return lvl >= MAX_LEVEL ? 0 : MagicTreeConfig.spec(lvl).upgradeGem();
    }

    public static int getHarvestGemCost(byte level) {
        return MagicTreeConfig.spec(level).harvestGem();
    }

    public static String formatGoldShort(long gold) {
        return MagicTreeConfig.formatGoldShort(gold);
    }

    public int getRemainingUpgradeGemCost() {
        byte lvl = clampLevel(this.level);
        if (!this.isUpgrade || lvl >= MAX_LEVEL) {
            return 0;
        }
        int fullCost = getUpgradeGemCost(lvl);
        if (fullCost <= 0) {
            return 0;
        }
        long totalMs = getTimeUpgrade();
        if (totalMs <= 0L) {
            return 0;
        }
        long remainMs = (this.lastTimeUpgrade + totalMs) - System.currentTimeMillis();
        if (remainMs <= 0L) {
            return 0;
        }
        int scaled = (int) Math.ceil((double) fullCost * (double) remainMs / (double) totalMs);
        return Math.max(1, Math.min(fullCost, scaled));
    }

    public int getRemainingHarvestGemCost() {
        byte lvl = clampLevel(this.level);
        int maxPea = getMaxPea();
        int missingPeas = maxPea - this.currPeas;
        if (this.isUpgrade || missingPeas <= 0 || maxPea <= 0) {
            return 0;
        }
        int fullCost = getHarvestGemCost(lvl);
        if (fullCost <= 0) {
            return 0;
        }
        long secPerPea = getSecondPerPea();
        long totalSec = (long) maxPea * secPerPea;
        long remainSec = (long) (missingPeas - 1) * secPerPea + getSecondPea();
        if (remainSec <= 0L) {
            return 1;
        }
        int scaled = (int) Math.ceil((double) fullCost * (double) remainSec / (double) totalSec);
        return Math.max(1, Math.min(fullCost, scaled));
    }

    public void update() {
        if (!isUpgrade) {
            byte maxPea = this.getMaxPea();
            if (this.currPeas < maxPea) {
                long elapsedSec = (System.currentTimeMillis() - lastTimeHarvest) / 1000L;
                if (elapsedSec > 0L) {
                    long secondPerPea = getSecondPerPea();
                    long numPeaRelease = elapsedSec / secondPerPea;
                    if (numPeaRelease > 0L) {
                        long updatedPeas = (long) this.currPeas + numPeaRelease;
                        if (updatedPeas >= maxPea) {
                            this.currPeas = maxPea;
                            this.lastTimeHarvest = System.currentTimeMillis();
                        } else {
                            this.currPeas = (int) updatedPeas;
                            this.lastTimeHarvest += numPeaRelease * secondPerPea * 1000L;
                        }
                    }
                }
            }
        } else {
            if (Util.canDoWithTime(lastTimeUpgrade, getTimeUpgrade())) {
                if (this.level < MAX_LEVEL) {
                    this.level++;
                }
                this.isUpgrade = false;
                this.currPeas = this.getMaxPea();
                this.lastTimeHarvest = System.currentTimeMillis();
            }
        }
    }

    public void loadMagicTree() {
        if (this.player == null || this.player.getSession() == null) {
            return;
        }
        Message msg;
        try {
            byte lvl = clampLevel(this.level);
            byte g = (player.gender >= 0 && player.gender <= 2) ? player.gender : 0;
            int[][] stagePos = MagicTreeConfig.posPeasForLevel(lvl);
            short[] treePos = MagicTreeConfig.treePosForGender(g);
            int maxPeas = Math.min(getMaxPea(), stagePos.length);

            msg = new Message(-34);
            msg.writer().writeByte(0);
            msg.writer().writeShort(resolveTreeIconId(g, lvl));
            msg.writer().writeUTF("Đậu thần cấp " + lvl);
            msg.writer().writeShort(treePos[0]);
            msg.writer().writeShort(treePos[1]);
            msg.writer().writeByte(lvl);
            msg.writer().writeShort(this.currPeas);
            msg.writer().writeShort(maxPeas);
            msg.writer().writeUTF("Đang kết hạt\nCây lớn sinh nhiều hạt hơn");
            msg.writer().writeInt(this.isUpgrade ? getSecondUpgrade() : getSecondPea());
            msg.writer().writeByte(maxPeas);
            for (int i = 0; i < maxPeas; i++) {
                msg.writer().writeByte(stagePos[i][0]);
                msg.writer().writeByte(stagePos[i][1]);
            }
            msg.writer().writeBoolean(this.isUpgrade);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(MagicTree.class, e);
        }
    }

    public void openMenuTree() {
        if (this.player == null || this.player.getSession() == null) {
            return;
        }
        this.update();
        if (this.player.idMark != null) {
            this.player.idMark.clearActiveMenu();
        }
        Message msg;
        try {
            byte lvl = clampLevel(this.level);
            msg = new Message(-34);
            msg.writer().writeByte(1);
            if (!isUpgrade) {
                msg.writer().writeUTF("Thu\nhoạch");
                if (lvl < MAX_LEVEL) {
                    msg.writer().writeUTF(getTextMenuUpgrade());
                }
                if (this.currPeas < this.getMaxPea()) {
                    msg.writer().writeUTF("Kết hạt\nnhanh\n" + getRemainingHarvestGemCost() + " ngọc");
                    this.player.idMark.setIndexMenu(ConstNpc.MAGIC_TREE_NON_UPGRADE_LEFT_PEA);
                } else {
                    this.player.idMark.setIndexMenu(ConstNpc.MAGIC_TREE_NON_UPGRADE_FULL_PEA);
                }
            } else {
                long goldReturn = getUpgradeGoldCost(lvl) / 2L;
                msg.writer().writeUTF("Nâng cấp\nnhanh\n" + getRemainingUpgradeGemCost() + " ngọc");
                msg.writer().writeUTF("Hủy\nnâng cấp\nhồi " + formatGoldShort(goldReturn) + "\nvàng");
                this.player.idMark.setIndexMenu(ConstNpc.MAGIC_TREE_UPGRADE);
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(MagicTree.class, e);
        }
    }

    public void harvestPea() {
        if (this.player == null || this.currPeas <= 0) {
            return;
        }
        int currPeasTemp = this.currPeas;
        this.currPeas = this.addPeaHarvest(this.level, this.currPeas);
        if (this.currPeas == currPeasTemp) {
            if (this.player.getSession() != null) {
                Service.gI().sendThongBao(player, "Hành trang và rương đồ đã đầy, không thể thu hoạch đậu!");
            }
            return;
        }
        this.lastTimeHarvest = System.currentTimeMillis();
        InventoryService.gI().sendItemBags(player);
        MainTaskService.gI().checkDoneTaskHarvestBean(this.player);
        if (this.player.getSession() == null) {
            return;
        }
        Message msg;
        try {
            msg = new Message(-34);
            msg.writer().writeByte(2);
            msg.writer().writeShort(this.currPeas);
            msg.writer().writeInt(getSecondPea());
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(MagicTree.class, e);
        }
    }

    public void showConfirmUpgradeMagicTree() {
        if (this.isUpgrade || this.level >= MAX_LEVEL
                || this.player == null || this.player.zone == null || this.player.zone.map == null) {
            return;
        }
        Npc dauThan = NpcManager.getByIdAndMap(ConstNpc.DAU_THAN, this.player.zone.map.mapId);
        if (dauThan == null) {
            return;
        }
        NpcMenu.of(dauThan, "Bạn có chắc chắn nâng cấp cây đậu?")
                .add("OK", p -> {
                    if (p.magicTree != null) {
                        p.magicTree.upgradeMagicTree();
                    }
                })
                .addClose("Từ chối")
                .send(player);
    }

    public void showConfirmUnuppgradeMagicTree() {
        if (!this.isUpgrade
                || this.player == null || this.player.zone == null || this.player.zone.map == null) {
            return;
        }
        Npc dauThan = NpcManager.getByIdAndMap(ConstNpc.DAU_THAN, this.player.zone.map.mapId);
        if (dauThan == null) {
            return;
        }
        NpcMenu.of(dauThan, "Bạn có chắc chắn hủy nâng cấp cây đậu?")
                .add("OK", p -> {
                    if (p.magicTree != null) {
                        p.magicTree.unupgradeMagicTree();
                    }
                })
                .addClose("Từ chối")
                .send(player);
    }

    public void upgradeMagicTree() {
        if (this.player == null || this.isUpgrade || this.level >= MAX_LEVEL) {
            return;
        }
        long goldRequire = getUpgradeGoldCost(this.level);
        if (this.player.inventory.gold < goldRequire) {
            if (this.player.getSession() != null) {
                Service.gI().sendThongBao(player, "Bạn không đủ vàng để nâng cấp, còn thiếu "
                        + Util.formatNumber(goldRequire - this.player.inventory.gold) + " vàng nữa");
            }
            return;
        }
        this.player.inventory.gold -= goldRequire;
        this.isUpgrade = true;
        this.lastTimeUpgrade = System.currentTimeMillis();
        if (this.player.getSession() != null) {
            PlayerService.gI().sendInfoHpMpMoney(this.player);
            this.loadMagicTree();
        }
    }

    public void unupgradeMagicTree() {
        if (this.player == null) {
            return;
        }
        this.update();
        if (!this.isUpgrade) {
            if (this.player.getSession() != null) {
                this.loadMagicTree();
            }
            return;
        }
        long goldCost = getUpgradeGoldCost(this.level);
        long goldReturn = goldCost / 2L;
        this.isUpgrade = false;
        this.player.inventory.addGoldClamped(goldReturn);
        if (this.player.getSession() != null) {
            PlayerService.gI().sendInfoHpMpMoney(this.player);
            this.loadMagicTree();
        }
    }

    public void fastRespawnPea() {
        if (this.player == null) {
            return;
        }
        this.update();
        if (this.isUpgrade || this.currPeas >= this.getMaxPea()) {
            if (this.player.getSession() != null) {
                this.loadMagicTree();
            }
            return;
        }
        int gemRequired = getRemainingHarvestGemCost();
        if (gemRequired <= 0) {
            this.currPeas = this.getMaxPea();
            this.lastTimeHarvest = System.currentTimeMillis();
            if (this.player.getSession() != null) {
                this.loadMagicTree();
            }
            return;
        }
        if (this.player.inventory.gem >= gemRequired) {
            this.player.inventory.gem -= gemRequired;
            this.currPeas = this.getMaxPea();
            this.lastTimeHarvest = System.currentTimeMillis();
            if (this.player.getSession() != null) {
                Service.gI().sendMoney(player);
                this.loadMagicTree();
            }
        } else if (this.player.getSession() != null) {
            Service.gI().sendThongBao(player, "Bạn không đủ ngọc để kết hạt nhanh, còn thiếu "
                    + (gemRequired - this.player.inventory.gem) + " ngọc.");
        }
    }

    public void fastUpgradeMagicTree() {
        if (this.player == null || !this.isUpgrade || this.level >= MAX_LEVEL) {
            return;
        }
        this.update();
        if (!this.isUpgrade || this.level >= MAX_LEVEL) {
            if (this.player.getSession() != null) {
                this.loadMagicTree();
            }
            return;
        }
        int upgradeGemCost = getRemainingUpgradeGemCost();
        if (upgradeGemCost <= 0) {
            this.level++;
            this.isUpgrade = false;
            this.currPeas = this.getMaxPea();
            this.lastTimeHarvest = System.currentTimeMillis();
            if (this.player.getSession() != null) {
                this.loadMagicTree();
            }
            return;
        }
        if (this.player.inventory.gem >= upgradeGemCost) {
            this.player.inventory.gem -= upgradeGemCost;
            this.level++;
            this.isUpgrade = false;
            this.currPeas = this.getMaxPea();
            this.lastTimeHarvest = System.currentTimeMillis();
            if (this.player.getSession() != null) {
                Service.gI().sendMoney(player);
                this.loadMagicTree();
                Service.gI().sendThongBao(player, "Nâng cấp nhanh thành công! Bạn đã mất " + upgradeGemCost + " ngọc.");
            }
        } else if (this.player.getSession() != null) {
            Service.gI().sendThongBao(player, "Bạn không đủ ngọc để nâng cấp nhanh, còn thiếu "
                    + (upgradeGemCost - this.player.inventory.gem) + " ngọc.");
        }
    }

    public byte getMaxPea() {
        return MagicTreeConfig.spec(this.level).maxPeas();
    }

    public int getSecondPerPea() {
        return MagicTreeConfig.spec(this.level).secondsPerPea();
    }

    private int getSecondPea() {
        long timePeaRelease = lastTimeHarvest + getSecondPerPea() * 1000L;
        long secondLeft = (timePeaRelease - System.currentTimeMillis()) / 1000L;
        if (secondLeft <= 0L) {
            return 0;
        }
        return (int) Math.min(secondLeft, Integer.MAX_VALUE);
    }

    private int getSecondUpgrade() {
        long secondLeft = (lastTimeUpgrade + getTimeUpgrade() - System.currentTimeMillis()) / 1000L;
        if (secondLeft <= 0L) {
            return 0;
        }
        return (int) Math.min(secondLeft, Integer.MAX_VALUE);
    }

    private String getTextMenuUpgrade() {
        LevelSpec spec = MagicTreeConfig.spec(this.level);
        StringBuilder text = new StringBuilder("Nâng cấp\n");
        if (spec.days() != 0) {
            text.append(spec.days()).append('d');
        }
        if (spec.hours() != 0) {
            text.append(spec.hours()).append('h');
        }
        if (spec.mins() != 0) {
            text.append(spec.mins()).append('\'');
        }
        text.append('\n').append(formatGoldShort(spec.gold())).append("\nvàng");
        return text.toString();
    }

    private long getTimeUpgrade() {
        return MagicTreeConfig.spec(this.level).upgradeDurationMillis();
    }

    public void dispose() {
        this.player = null;
    }

    public int addPeaHarvest(byte level, int quantity) {
        byte lvl = clampLevel(level);
        Item pea = ItemService.gI().createNewItem(PEA_TEMP[lvl - 1], quantity);
        ItemService.gI().copyTemplateOptions(pea);
        InventoryService.gI().addItemBag(player, pea);
        int afterBag = pea.quantity;
        if (pea.quantity > 0) {
            InventoryService.gI().addItemBox(player, pea);
            if (pea.quantity < afterBag && this.player.getSession() != null) {
                InventoryService.gI().syncItemBox(player);
            }
        }
        if (pea.quantity < quantity && this.player.getSession() != null) {
            Service.gI().sendThongBao(player, "Bạn vừa thu hoạch được " + (quantity - pea.quantity) + " hạt " + pea.template.name);
        }
        return pea.quantity;
    }
}
