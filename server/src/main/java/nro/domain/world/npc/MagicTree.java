package nro.domain.world.npc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import nro.app.Manager;
import nro.consts.ConstItem;
import nro.consts.ConstNpc;
import nro.db.codec.JsonCodec;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.player.PlayerService;
import nro.domain.player.system.Template.NpcTemplate;
import nro.domain.task.MainTaskService;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;

public class MagicTree {

    public static final byte MAX_LEVEL = 11;

    public static final short[] PEA_TEMP = {
        ConstItem.DAU_THAN_CAP_1,
        ConstItem.DAU_THAN_CAP_2,
        ConstItem.DAU_THAN_CAP_3,
        ConstItem.DAU_THAN_CAP_4,
        ConstItem.DAU_THAN_CAP_5,
        ConstItem.DAU_THAN_CAP_6,
        ConstItem.DAU_THAN_CAP_7,
        ConstItem.DAU_THAN_CAP_8,
        ConstItem.DAU_THAN_CAP_9,
        ConstItem.DAU_THAN_CAP_10,
        ConstItem.DAU_THAN_CAP_11
    };

    private static final byte[] IMAGE_STAGE_BY_LEVEL = {0, 1, 2, 3, 3, 4, 4, 5, 5, 6, 6};

    private static final int[][][] POS_PEAS = {
        {{19, 22}, {-1, 16}, {3, 10}, {19, 8}, {9, 0}},
        {{-1, 27}, {22, 35}, {15, 24}, {0, 17}, {-1, 7}, {26, 5}, {5, 0}},
        {{25, 41}, {-1, 40}, {25, 34}, {3, 32}, {25, 23}, {10, 19}, {2, 12}, {17, 10}, {4, 5}},
        {{3, 44}, {21, 49}, {25, 39}, {4, 30}, {29, 25}, {0, 18}, {21, 15}, {14, 39}, {18, 25}, {4, 7}, {15, 0}},
        {{21, 58}, {0, 56}, {18, 48}, {10, 0}, {25, 38}, {0, 26}, {14, 28}, {25, 16}, {1, 14}, {22, 7}, {10, 14}, {28, 23}, {15, 16}},
        {{25, 63}, {0, 66}, {21, 52}, {3, 55}, {14, 60}, {3, 45}, {22, 43}, {10, 35}, {22, 28}, {3, 28}, {18, 17}, {3, 14}, {17, 6}, {11, 22}, {6, 1}},
        {{32, 86}, {5, 77}, {25, 77}, {8, 89}, {29, 68}, {4, 63}, {18, 61}, {33, 53}, {8, 48}, {26, 39}, {11, 36}, {33, 23}, {18, 25}, {4, 20}, {26, 12}, {12, 7}, {19, 0}}
    };

    // days - hours - mins - gold - upgradeGem - harvestGem - minsPerPea - maxPeas
    private static final int[][] PEA_UPGRADE = {
        {0, 0, 10, 5_000_000, 10, 1, 1, 5},
        {0, 1, 40, 10_000_000, 50, 2, 5, 7},
        {0, 16, 40, 20_000_000, 100, 5, 10, 9},
        {1, 13, 0, 50_000_000, 200, 7, 15, 10},
        {2, 21, 0, 100_000_000, 500, 9, 20, 11},
        {4, 18, 0, 200_000_000, 1_000, 12, 25, 12},
        {7, 13, 0, 400_000_000, 2_000, 15, 30, 13},
        {12, 10, 0, 800_000_000, 4_000, 20, 35, 14},
        {21, 4, 0, 1_200_000_000, 7_500, 25, 40, 15},
        {30, 15, 0, 2_000_000_000, 10_000, 30, 45, 16},
        {0, 0, 0, 0, 0, 35, 50, 17}
    };

    private static final short[][] POS_MAGIC_TREE = {{348, 336}, {372, 336}, {348, 336}};

    private static volatile short[] cachedTreeIcons;
    private static volatile String cachedTreeIconsRaw;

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
        if (rawLevel < 1) {
            return 1;
        }
        if (rawLevel > MAX_LEVEL) {
            return MAX_LEVEL;
        }
        return (byte) rawLevel;
    }

    public static void invalidateIconCache() {
        cachedTreeIcons = null;
        cachedTreeIconsRaw = null;
    }

    public static short resolveTreeIconId(byte gender, byte level) {
        int g = (gender >= 0 && gender <= 2) ? gender : 0;
        int lvl = clampLevel(level);
        short[] icons = getConfiguredTreeIcons();
        if (icons != null) {
            if (icons.length >= 3 * MAX_LEVEL) {
                return icons[g * MAX_LEVEL + (lvl - 1)];
            }
            if (icons.length >= 21) {
                return icons[g * 7 + IMAGE_STAGE_BY_LEVEL[lvl - 1]];
            }
        }
        Logger.error("MagicTree: npc_template id=4 icon_ids_json missing or invalid (len="
                + (icons == null ? 0 : icons.length) + ")\n");
        return 0;
    }

    private static short[] getConfiguredTreeIcons() {
        String raw = null;
        for (int i = 0; i < Manager.NPC_TEMPLATES.size(); i++) {
            NpcTemplate tpl = Manager.NPC_TEMPLATES.get(i);
            if (tpl != null && tpl.id == ConstNpc.DAU_THAN) {
                raw = tpl.iconIdsJson;
                break;
            }
        }
        if (raw == null || raw.isBlank()) {
            return null;
        }
        if (raw.equals(cachedTreeIconsRaw) && cachedTreeIcons != null) {
            return cachedTreeIcons;
        }
        JsonArray arr = JsonCodec.parseArray(raw);
        if (arr == null || arr.isEmpty()) {
            return null;
        }
        short[] parsed = new short[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            JsonElement el = arr.get(i);
            if (el != null && el.isJsonPrimitive()) {
                parsed[i] = (short) JsonCodec.getInt(el, 0);
            }
        }
        cachedTreeIconsRaw = raw;
        cachedTreeIcons = parsed;
        return parsed;
    }

    public static int getPeaLevel(int itemTemplateId) {
        for (int i = 0; i < PEA_TEMP.length; i++) {
            if (PEA_TEMP[i] == itemTemplateId) {
                return i + 1;
            }
        }
        return -1;
    }

    public static boolean isPeaItem(Item item) {
        return item != null
                && item.isNotNullItem()
                && (item.template.type == 6 || getPeaLevel(item.template.id) > 0);
    }

    public static long getUpgradeGoldCost(byte level) {
        byte lvl = clampLevel(level);
        if (lvl >= MAX_LEVEL) {
            return 0L;
        }
        return PEA_UPGRADE[lvl - 1][3];
    }

    public static int getUpgradeGemCost(byte level) {
        byte lvl = clampLevel(level);
        if (lvl >= MAX_LEVEL) {
            return 0;
        }
        return PEA_UPGRADE[lvl - 1][4];
    }

    public static int getHarvestGemCost(byte level) {
        return PEA_UPGRADE[clampLevel(level) - 1][5];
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

    public static String formatGoldShort(long gold) {
        if (gold >= 1_000_000_000L) {
            if (gold % 1_000_000_000L == 0) {
                return (gold / 1_000_000_000L) + " Tỷ";
            }
            if (gold % 100_000_000L == 0) {
                return (gold / 1_000_000_000L) + "." + ((gold % 1_000_000_000L) / 100_000_000L) + " Tỷ";
            }
        }
        if (gold >= 1_000_000L) {
            if (gold % 1_000_000L == 0) {
                return (gold / 1_000_000L) + " Tr";
            }
            if (gold % 100_000L == 0) {
                return (gold / 1_000_000L) + "." + ((gold % 1_000_000L) / 100_000L) + " Tr";
            }
        }
        if (gold >= 1_000L) {
            if (gold % 1_000L == 0) {
                return (gold / 1_000L) + " k";
            }
            if (gold % 100L == 0) {
                return (gold / 1_000L) + "." + ((gold % 1_000L) / 100L) + " k";
            }
        }
        return String.valueOf(gold);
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
            int[][] stagePos = POS_PEAS[IMAGE_STAGE_BY_LEVEL[lvl - 1]];
            int maxPeas = Math.min(getMaxPea(), stagePos.length);

            msg = new Message(-34);
            msg.writer().writeByte(0);
            msg.writer().writeShort(resolveTreeIconId(g, lvl));
            msg.writer().writeUTF("Đậu thần cấp " + lvl);
            msg.writer().writeShort(POS_MAGIC_TREE[g][0]);
            msg.writer().writeShort(POS_MAGIC_TREE[g][1]);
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
        if (this.player == null || !this.isUpgrade) {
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
        if (this.player == null || this.isUpgrade || this.currPeas >= this.getMaxPea()) {
            return;
        }
        int gemRequired = getRemainingHarvestGemCost();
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
        if (!this.isUpgrade) {
            this.loadMagicTree();
            return;
        }
        int upgradeGemCost = getRemainingUpgradeGemCost();
        if (upgradeGemCost <= 0) {
            this.level++;
            this.isUpgrade = false;
            this.currPeas = this.getMaxPea();
            this.lastTimeHarvest = System.currentTimeMillis();
            this.loadMagicTree();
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
        return (byte) PEA_UPGRADE[clampLevel(this.level) - 1][7];
    }

    public int getSecondPerPea() {
        return Math.max(1, PEA_UPGRADE[clampLevel(this.level) - 1][6]) * 60;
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
        byte lvl = clampLevel(this.level);
        StringBuilder text = new StringBuilder("Nâng cấp\n");
        int d = PEA_UPGRADE[lvl - 1][0];
        int h = PEA_UPGRADE[lvl - 1][1];
        int m = PEA_UPGRADE[lvl - 1][2];
        if (d != 0) {
            text.append(d).append('d');
        }
        if (h != 0) {
            text.append(h).append('h');
        }
        if (m != 0) {
            text.append(m).append('\'');
        }
        text.append('\n').append(formatGoldShort(getUpgradeGoldCost(lvl))).append("\nvàng");
        return text.toString();
    }

    private long getTimeUpgrade() {
        byte lvl = clampLevel(this.level);
        int d = PEA_UPGRADE[lvl - 1][0];
        int h = PEA_UPGRADE[lvl - 1][1];
        int m = PEA_UPGRADE[lvl - 1][2];
        return d * 24L * 60L * 60L * 1000L + h * 60L * 60L * 1000L + m * 60L * 1000L;
    }

    public void dispose() {
        this.player = null;
    }

    public int addPeaHarvest(byte level, int quantity) {
        byte lvl = clampLevel(level);
        Item pea = ItemService.gI().createNewItem(PEA_TEMP[lvl - 1], quantity);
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
