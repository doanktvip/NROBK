package nro.domain.player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import nro.consts.ConstTaskBadges;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.task.BadgesTaskService;

/**
 *
 * @author By Mr Blue
 *
 */
public class Inventory {

    public static final long DEFAULT_LIMIT_GOLD = 2_000_000_000L;
    public static final long GOLD_LIMIT_EXPAND_STEP = 1_000_000_000L;
    public static final long MAX_LIMIT_GOLD = 200_000_000_000L;
    public static final long LIMIT_GOLD = MAX_LIMIT_GOLD;
    public static final int LIMIT_CURRENCY = 2_000_000_000;
    public static final int LIMIT_GEM_RUBY = LIMIT_CURRENCY;
    public static final int BODY_SLOT_COUNT = 17;
    public static final int DEFAULT_BAG_SLOTS = 20;
    public static final int DEFAULT_BOX_SLOTS = 20;
    public static final int DEFAULT_BOX_CAITRANG_SLOTS = 20;
    public static final int MAX_ITEMS_BAG = 80;
    public static final int MAX_ITEMS_BOX = 100;
    public static final int MAX_ITEMS_BOX_CAITRANG = 100;
    public static final int MAX_ITEMS_BOX_LUCKY_ROUND = 100;
    public static final int MAX_ITEMS_DA_BAN = 10;
    public Item trainArmor;
    public List<Item> itemsBody;
    public List<Item> itemsBag;
    public List<Item> itemsBox;
    public List<Item> itemsBoxCaiTrang;

    public List<Item> itemsBoxLuckyRound;
    public List<Item> itemsDaBan;

    public long gold;
    public long limitGold = DEFAULT_LIMIT_GOLD;
    public int gem;
    public int ruby;
    public int capsuleBang;
    public int diemNap;
    public int diemSanBoss;

    public Inventory() {
        itemsBody = new ArrayList<>();
        itemsBag = new ArrayList<>();
        itemsBox = new ArrayList<>();
        itemsBoxCaiTrang = new ArrayList<>();
        itemsBoxLuckyRound = new ArrayList<>();
        itemsDaBan = new ArrayList<>();
    }

    public int getGem() {
        return this.gem;
    }

    public int getParam(Item it, int id) {
        for (ItemOption op : it.itemOptions) {
            if (op != null && op.optionTemplate.id == id) {
                return op.param;
            }
        }
        return 0;
    }

    public boolean haveOption(List<Item> l, int index, int id) {
        Item it = l.get(index);
        if (it != null && it.isNotNullItem()) {
            return it.itemOptions.stream().anyMatch(op -> op != null && op.optionTemplate.id == id);
        }
        return false;
    }

    public void subGem(int num) {
        this.gem -= num;
    }

    public void subGold(int num) {
        this.gold -= num;
    }

    public long getLimitGold() {
        return Math.max(DEFAULT_LIMIT_GOLD, Math.min(this.limitGold, MAX_LIMIT_GOLD));
    }

    public void setLimitGold(long limit) {
        this.limitGold = Math.max(DEFAULT_LIMIT_GOLD, Math.min(limit, MAX_LIMIT_GOLD));
    }

    public boolean expandLimitGold(long step) {
        long current = getLimitGold();
        if (step <= 0 || current >= MAX_LIMIT_GOLD) {
            return false;
        }
        long next = current > MAX_LIMIT_GOLD - step ? MAX_LIMIT_GOLD : current + step;
        this.limitGold = next;
        return true;
    }

    public boolean canAddGold(long amount) {
        if (amount < 0) {
            return false;
        }
        long limit = getLimitGold();
        if (this.gold >= limit) {
            return amount == 0;
        }
        return amount <= (limit - this.gold);
    }

    public long addGoldClamped(long amount) {
        long limit = getLimitGold();
        if (this.gold < 0) {
            this.gold = 0;
        }
        if (amount <= 0) {
            if (this.gold > limit) {
                this.gold = limit;
            }
            return this.gold;
        }
        long room = Math.max(0L, limit - this.gold);
        this.gold += Math.min(amount, room);
        return this.gold;
    }

    public void addGold(int gold) {
        addGoldClamped(gold);
    }

    public boolean canAddGem(int amount) {
        if (amount <= 0) {
            return false;
        }
        long current = Math.max(0L, this.gem);
        return current + amount <= LIMIT_CURRENCY;
    }

    public int addGemClamped(int amount) {
        if (this.gem < 0) {
            this.gem = 0;
        }
        if (amount <= 0) {
            return this.gem;
        }
        this.gem = (int) Math.min((long) this.gem + amount, LIMIT_GEM_RUBY);
        return this.gem;
    }

    public boolean canAddRuby(int amount) {
        if (amount <= 0) {
            return false;
        }
        long current = Math.max(0L, this.ruby);
        return current + amount <= LIMIT_GEM_RUBY;
    }

    public int addRubyClamped(int amount) {
        if (this.ruby < 0) {
            this.ruby = 0;
        }
        if (amount <= 0) {
            return this.ruby;
        }
        this.ruby = (int) Math.min((long) this.ruby + amount, LIMIT_GEM_RUBY);
        return this.ruby;
    }

    public int addCapsuleBang(int amount) {
        if (this.capsuleBang < 0) {
            this.capsuleBang = 0;
        }
        if (amount <= 0) {
            return this.capsuleBang;
        }
        this.capsuleBang = (int) Math.min((long) this.capsuleBang + amount, LIMIT_CURRENCY);
        return this.capsuleBang;
    }

    public int addDiemNap(int amount) {
        if (this.diemNap < 0) {
            this.diemNap = 0;
        }
        if (amount <= 0) {
            return this.diemNap;
        }
        this.diemNap = (int) Math.min((long) this.diemNap + amount, LIMIT_CURRENCY);
        return this.diemNap;
    }

    public int addDiemSanBoss(int amount) {
        if (this.diemSanBoss < 0) {
            this.diemSanBoss = 0;
        }
        if (amount <= 0) {
            return this.diemSanBoss;
        }
        this.diemSanBoss = (int) Math.min((long) this.diemSanBoss + amount, LIMIT_CURRENCY);
        return this.diemSanBoss;
    }

    public void dispose() {
        if (this.trainArmor != null) {
            this.trainArmor.dispose();
        }
        this.trainArmor = null;
        if (this.itemsBody != null) {
            for (Item it : this.itemsBody) {
                it.dispose();
            }
            this.itemsBody.clear();
        }
        if (this.itemsBag != null) {
            for (Item it : this.itemsBag) {
                it.dispose();
            }
            this.itemsBag.clear();
        }
        if (this.itemsBox != null) {
            for (Item it : this.itemsBox) {
                it.dispose();
            }
            this.itemsBox.clear();
        }
        if (this.itemsBoxCaiTrang != null) {
            for (Item it : this.itemsBoxCaiTrang) {
                it.dispose();
            }
            this.itemsBoxCaiTrang.clear();
        }
        if (this.itemsBoxLuckyRound != null) {
            for (Item it : this.itemsBoxLuckyRound) {
                it.dispose();
            }
            this.itemsBoxLuckyRound.clear();
        }
        if (this.itemsDaBan != null) {
            for (Item it : this.itemsDaBan) {
                it.dispose();
            }
            this.itemsDaBan.clear();
        }
        this.itemsBody = null;
        this.itemsBag = null;
        this.itemsBox = null;
        this.itemsBoxCaiTrang = null;
        this.itemsBoxLuckyRound = null;
        this.itemsDaBan = null;
    }

    public void checkAndUpdateMeRongBadges(Player player) {
        Set<Integer> checkedItemIds = new HashSet<>();

        List<List<Item>> inventories = Arrays.asList(
                this.itemsBag,
                this.itemsBox,
                this.itemsBody
        );

        for (List<Item> inventory : inventories) {
            for (Item item : inventory) {
                if (item != null && isPermanent(item)) {
                    int itemId = item.template.id;
                    if (itemId >= 1765 && itemId <= 1771 && !checkedItemIds.contains(itemId)) {
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.ME_RONG, 1);
                        checkedItemIds.add(itemId);
                    }
                }
            }
        }
    }

    private boolean isPermanent(Item item) {
        return item != null && !item.hasExpiry();
    }
}
