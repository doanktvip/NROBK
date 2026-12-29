package nro.domain.item;

import nro.consts.ConstOption;
import nro.domain.player.system.Template;
import nro.domain.player.system.Template.ItemTemplate;
import nro.domain.world.npc.MagicTree;
import nro.utils.Util;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public class Item {

    public ItemTemplate template;
    private static Map<String, String> OPTION_STRING = new HashMap<String, String>();

    public String info;

    public String content;

    public int quantity;

    public int quantityGD = 0;

    public List<ItemOption> itemOptions;

    public long createTime;
    public int id;
    public Object text;
    public long expire;
    public Iterable<ItemOption> options;

    public boolean isNotNullItem() {
        return this.template != null;
    }

    public String getName() {
        return template.name;
    }

    public Item() {
        this.itemOptions = new ArrayList<>();
        this.createTime = System.currentTimeMillis();
    }

    public Item(short itemId) {
        this.template = ItemService.gI().getTemplate(itemId);
        this.itemOptions = new ArrayList<>();
        this.createTime = System.currentTimeMillis();
    }

    public String getInfo() {
        String strInfo = "";
        for (ItemOption itemOption : itemOptions) {
            strInfo += itemOption.getOptionString();
        }
        return strInfo;
    }

    public String getContent() {
        return "Yêu cầu sức mạnh " + this.template.strRequire + " trở lên";
    }

    public void dispose() {
        this.template = null;
        this.info = null;
        this.content = null;
        if (this.itemOptions != null) {
            for (ItemOption io : this.itemOptions) {
                io.dispose();
            }
            this.itemOptions.clear();
        }
        this.itemOptions = null;
    }

    public static class ItemOption {

        public int param;

        public Template.ItemOptionTemplate optionTemplate;

        public ItemOption() {
        }

        public ItemOption(ItemOption io) {
            this.param = io.param;
            this.optionTemplate = io.optionTemplate;
        }

        public ItemOption(int tempId, int param) {
            this.optionTemplate = ItemService.gI().getItemOptionTemplate(tempId);
            this.param = param;
        }

        public ItemOption(Template.ItemOptionTemplate temp, int param) {
            this.optionTemplate = temp;
            this.param = param;
        }

        public String getOptionString() {
            return Util.replace(this.optionTemplate.name, "#", String.valueOf(this.param));
        }

        public void dispose() {
            this.optionTemplate = null;
        }

        @Override
        public String toString() {
            final String n = "\"";
            return "{"
                    + n + "id" + n + ":" + n + optionTemplate.id + n + ","
                    + n + "param" + n + ":" + n + param + n
                    + "}";
        }

        public String getOptionString(int param) {
            String key = this.optionTemplate.name + "#" + param + "#";
            String value = OPTION_STRING.get(key);
            if (value == null) {
                value = Util.replace(this.optionTemplate.name, "#", String.valueOf(param));
                OPTION_STRING.put(key, value);
            }
            return value;
        }
    }

    public short getId() {
        return template.id;
    }

    public byte getType() {
        return template.type;
    }

    public boolean isSKH() {
        if (itemOptions == null) {
            return false;
        }
        for (ItemOption itemOption : itemOptions) {
            if (itemOption != null && itemOption.optionTemplate != null
                    && ConstOption.isSetKichHoat(itemOption.optionTemplate.id)) {
                return true;
            }
        }
        return false;
    }

    public boolean isNoTrade() {
        if (MagicTree.isPeaItem(this)) {
            return true;
        }
        if (itemOptions == null) {
            return false;
        }
        for (ItemOption itemOption : itemOptions) {
            if (itemOption != null && itemOption.optionTemplate != null
                    && ConstOption.isNoTrade(itemOption.optionTemplate.id)) {
                return true;
            }
        }
        return false;
    }

    public boolean isNoSellOrDrop() {
        if (itemOptions == null) {
            return false;
        }
        for (ItemOption itemOption : itemOptions) {
            if (itemOption != null && itemOption.optionTemplate != null
                    && ConstOption.isNoSellOrDrop(itemOption.optionTemplate.id)) {
                return true;
            }
        }
        return false;
    }

    public boolean isConsignGold() {
        return isHaveOption(ConstOption.CONSIGN_GOLD);
    }

    public boolean isConsignGem() {
        return isHaveOption(ConstOption.CONSIGN_GEM);
    }

    public boolean hasExpiry() {
        if (itemOptions == null) {
            return false;
        }
        for (ItemOption itemOption : itemOptions) {
            if (itemOption != null && itemOption.optionTemplate != null
                    && ConstOption.isExpiryOption(itemOption.optionTemplate.id)) {
                return true;
            }
        }
        return false;
    }

    public long getRequiredPower() {
        long powerRequire = this.template != null ? this.template.strRequire : 0L;
        if (this.itemOptions != null) {
            for (ItemOption io : this.itemOptions) {
                if (io == null || io.optionTemplate == null) {
                    continue;
                }
                if (io.optionTemplate.id == ConstOption.REQUIRE_POWER_BILLION) {
                    powerRequire = Math.max(powerRequire, io.param * 1_000_000_000L);
                } else if (io.optionTemplate.id == ConstOption.REQUIRE_POWER) {
                    powerRequire = Math.max(powerRequire, (long) io.param);
                }
            }
        }
        return powerRequire;
    }

    public boolean isVaiTho() {
        if (this.template.id >= 0 && this.template.id <= 65) {
            return true;
        }
        return false;
    }

    public boolean isDTS() {
        if (this.template.id >= 1048 && this.template.id <= 1062) {
            return true;
        }
        return false;
    }

    public boolean isDTL() {
        if (this.template.id >= 555 && this.template.id <= 567) {
            return true;
        }
        return false;
    }

    public boolean isDHD() {
        if (this.template.id >= 650 && this.template.id <= 662) {
            return true;
        }
        return false;
    }

    public boolean isManhTS() {
        if (this.template.id >= 1066 && this.template.id <= 1070) {
            return true;
        }
        return false;
    }

    public boolean isGiayMau() {
        if (this.template.id == 1505) {
            return true;
        }
        return false;
    }

    public boolean isDaNangCap() {
        if (this.template.id >= 1074 && this.template.id <= 1078) {
            return true;
        } else if (this.template.id == -1) {
        }
        return false;
    }

    public int getOptionParam(int id) {
        for (int i = 0; i < this.itemOptions.size(); i++) {
            ItemOption itemOption = this.itemOptions.get(i);
            if (itemOption != null && itemOption.optionTemplate.id == id) {
                return itemOption.param;
            }
        }
        return 0;
    }

    public void addOptionParam(int id, int param) {
        for (int i = 0; i < this.itemOptions.size(); i++) {
            ItemOption itemOption = this.itemOptions.get(i);
            if (itemOption != null && itemOption.optionTemplate.id == id) {
                itemOption.param += param;
                return;
            }
        }
        this.itemOptions.add(new ItemOption(id, param));
    }

    public ItemOption getOptionDaPhaLe() {
        return switch (template.id) {
            case 20 ->
                new ItemOption(ConstOption.HP_PERCENT, 5);
            case 19 ->
                new ItemOption(ConstOption.KI_PERCENT, 5);
            case 18 ->
                new ItemOption(ConstOption.HP_REGEN_PERCENT_30S, 5);
            case 17 ->
                new ItemOption(ConstOption.KI_REGEN_PERCENT_30S, 5);
            case 16 ->
                new ItemOption(ConstOption.ATTACK_PERCENT, 3);
            case 15 ->
                new ItemOption(ConstOption.DEFENSE_PERCENT, 2);
            case 14 ->
                new ItemOption(ConstOption.DODGE_PERCENT, 2);

            case 441, 1416, 1426 ->
                new ItemOption(ConstOption.LIFESTEAL_HP_PERCENT, 5);
            case 442, 1417, 1427 ->
                new ItemOption(ConstOption.LIFESTEAL_KI_PERCENT, 5);
            case 443, 1418, 1428 ->
                new ItemOption(ConstOption.REFLECT_DAMAGE_PERCENT, 5);
            case 444, 1419, 1429 ->
                new ItemOption(ConstOption.ARMOR_PENETRATION_PERCENT, 5);
            case 445, 1420, 1430 ->
                new ItemOption(ConstOption.ARMOR_PENETRATION_PERCENT, 5);
            case 446, 1421, 1431 ->
                new ItemOption(ConstOption.MOB_GOLD_DROP_PERCENT, 5);
            case 447, 1422, 1432 ->
                new ItemOption(ConstOption.TNSM_PERCENT, 5);
            case 1433 ->
                new ItemOption(ConstOption.EXPLODE_ON_DEATH_CHANCE, 5);
            case 1434 ->
                new ItemOption(ConstOption.PET_TNSM_PERCENT, 5);
            default ->
                itemOptions.get(0);
        };
    }

    public boolean canPhaLeHoa() {
        return this.template != null && (this.template.type < 5 || this.template.type == 32);
    }

    public Item cloneItem() {
        Item item = new Item();
        item.itemOptions = new ArrayList<>();
        item.template = this.template;
        item.info = this.info;
        item.content = this.content;
        item.quantity = this.quantity;
        item.createTime = this.createTime;
        for (Item.ItemOption io : this.itemOptions) {
            item.itemOptions.add(new Item.ItemOption(io));
        }
        return item;
    }

    public String getOptionInfo() {
        StringJoiner optionInfo = new StringJoiner("\n");
        for (ItemOption io : this.itemOptions) {
            if (io != null && io.optionTemplate != null
                    && io.optionTemplate.id != ConstOption.UPGRADE_LEVEL
                    && io.optionTemplate.id != ConstOption.EMPTY_OPTION
                    && io.optionTemplate.id != ConstOption.CRYSTAL_STAR_MAX_SLOT
                    && io.optionTemplate.id != ConstOption.CRYSTAL_STAR_EQUIPPED
                    && io.optionTemplate.id != ConstOption.CRYSTAL_STAR_SEPARATOR
                    && io.optionTemplate.id != ConstOption.UNIDENTIFIED) {
                optionInfo.add(io.getOptionString());
            }
        }
        return optionInfo.toString();
    }

    public boolean isThanLinh() {
        if (this.template.id >= 555 && this.template.id <= 567) {
            return true;
        }
        return false;
    }

    public boolean isThucAn() {
        if (this.template.id >= 663 && this.template.id <= 667) {
            return true;
        }
        return false;
    }

    public String getOptionInfo(Item item) {
        boolean haveOption = false;
        boolean afterSeparator = false;
        StringJoiner optionInfo = new StringJoiner("\n");
        Item itC = this.cloneItem();
        ItemOption iodpl = item.getOptionDaPhaLe();
        for (ItemOption io : itC.itemOptions) {
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            if (io.optionTemplate.id == ConstOption.CRYSTAL_STAR_SEPARATOR) {
                afterSeparator = true;
                continue;
            }
            if (afterSeparator && !haveOption && io.optionTemplate.id == iodpl.optionTemplate.id) {
                io.param += iodpl.param;
                haveOption = true;
            }
            if (io.optionTemplate.id != ConstOption.UPGRADE_LEVEL
                    && io.optionTemplate.id != ConstOption.EMPTY_OPTION
                    && io.optionTemplate.id != ConstOption.CRYSTAL_STAR_MAX_SLOT
                    && io.optionTemplate.id != ConstOption.CRYSTAL_STAR_EQUIPPED
                    && io.optionTemplate.id != ConstOption.UNIDENTIFIED) {
                optionInfo.add(io.getOptionString());
            }
        }
        if (!haveOption) {
            optionInfo.add(iodpl.getOptionString());
        }
        itC.dispose();
        return optionInfo.toString();
    }

    public String getOptionInfoCuongHoa(Item item) {
        StringJoiner optionInfo = new StringJoiner("\n");
        Item itC = this.cloneItem();
        ItemOption iodpl = item.getOptionDaPhaLe();
        for (ItemOption io : itC.itemOptions) {
            if (io != null && io.optionTemplate != null
                    && io.optionTemplate.id != ConstOption.UPGRADE_LEVEL
                    && io.optionTemplate.id != ConstOption.EMPTY_OPTION
                    && io.optionTemplate.id != ConstOption.CRYSTAL_STAR_MAX_SLOT
                    && io.optionTemplate.id != ConstOption.CRYSTAL_STAR_EQUIPPED
                    && io.optionTemplate.id != ConstOption.CRYSTAL_STAR_SEPARATOR
                    && io.optionTemplate.id != ConstOption.UNIDENTIFIED) {
                optionInfo.add(io.getOptionString());
            }
        }
        optionInfo.add(iodpl.getOptionString());
        itC.dispose();
        return optionInfo.toString();
    }

    public void subOptionParam(int id, int param) {
        for (int i = 0; i < this.itemOptions.size(); i++) {
            ItemOption itemOption = this.itemOptions.get(i);
            if (itemOption != null && itemOption.optionTemplate.id == id) {
                itemOption.param -= param;
                return;
            }
        }
    }

    public boolean isDaNangCap1() {
        if (this.template.id >= 1074 && this.template.id <= 1078) {
            return true;
        } else if (this.template.id == -1) {
        }
        return false;
    }

    public String typeName() {
        switch (this.template.type) {
            case 0:
                return "Áo";
            case 1:
                return "Quần";
            case 2:
                return "Găng";
            case 3:
                return "Giày";
            case 4:
                return "Rada";
            default:
                return "";
        }
    }

    public String typeHanhTinh() {
        switch (this.template.id) {
            case 1071:
                return "Trái đất";
            case 1084:
                return "Trái đất";
            case 1072:
                return "Namếc";
            case 1085:
                return "Namếc";
            case 1073:
                return "Xayda";
            case 1086:
                return "Xayda";
            default:
                return "";
        }
    }

    public byte typeIdManh() {
        if (!isManhTS()) {
            return -1;
        }
        switch (this.template.id) {
            case 1066:
                return 0;
            case 1067:
                return 1;
            case 1070:
                return 2;
            case 1068:
                return 3;
            case 1069:
                return 4;
            default:
                return -1;
        }
    }

    public String typeNameManh() {
        switch (this.template.id) {
            case 1066:
                return "Áo";
            case 1067:
                return "Quần";
            case 1070:
                return "Găng";
            case 1068:
                return "Giày";
            case 1069:
                return "Nhẫn";
            default:
                return "";
        }
    }

    public String typeDanangcap() {
        switch (this.template.id) {
            case 1074:
                return "cấp 1";
            case 1075:
                return "cấp 2";
            case 1076:
                return "cấp 3";
            case 1077:
                return "cấp 4";
            case 1078:
                return "cấp 5";
            default:
                return "";
        }
    }

    public String typeDaMayman() {
        switch (this.template.id) {
            case 1079:
                return "cấp 1";
            case 1080:
                return "cấp 2";
            case 1081:
                return "cấp 3";
            case 1082:
                return "cấp 4";
            case 1083:
                return "cấp 5";
            default:
                return "";
        }

    }

    public boolean isDaMayMan() {
        return this.template.id >= 1079 && this.template.id <= 1083;
    }

    public boolean isCongThucVip() {
        return (this.template.id >= 1071 && this.template.id <= 1073) || (this.template.id >= 1084 && this.template.id <= 1086);
    }

    public boolean isDoKyGui() {
        if (this.template == null || isNoTrade() || isNoSellOrDrop()) {
            return false;
        }
        return isConsignGold()
                || isConsignGem()
                || this.template.type == 14
                || this.template.type == 15
                || (this.template.id >= 14 && this.template.id <= 20);
    }

    public String getInfoItem() {
        String strInfo = "|1|" + template.name + "\n|0|";
        for (ItemOption itemOption : itemOptions) {
            strInfo += itemOption.getOptionString() + "\n";
        }
        strInfo += "|2|" + template.description;
        return strInfo;
    }

    public boolean isHaveOption(int id) {
        if (this.itemOptions == null) {
            return false;
        }
        for (int i = 0; i < this.itemOptions.size(); i++) {
            ItemOption itemOption = this.itemOptions.get(i);
            if (itemOption != null && itemOption.optionTemplate != null && itemOption.optionTemplate.id == id) {
                return true;
            }
        }
        return false;
    }

    public boolean isSachTuyetKy() {
        return template.id == 1044 || template.id == 1211 || template.id == 1212;
    }

    public boolean isSachTuyetKy2() {
        return template.id >= 1278 && template.id <= 1280;
    }

    public ItemOption getOptionById(int id) {
        if (this.itemOptions == null) {
            return null;
        }
        for (ItemOption option : this.itemOptions) {
            if (option.optionTemplate != null && option.optionTemplate.id == id) {
                return option;
            }
        }
        return null;
    }

    public boolean hasOption(int optionId, int minParam) {
        for (ItemOption option : this.itemOptions) {
            if (option != null && option.optionTemplate != null
                    && option.optionTemplate.id == optionId && option.param >= minParam) {
                return true;
            }
        }
        return false;
    }

}
