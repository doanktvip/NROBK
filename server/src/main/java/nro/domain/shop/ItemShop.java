package nro.domain.shop;

import java.util.ArrayList;
import java.util.List;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.system.Template;

public class ItemShop {

    private static final short DEFAULT_CURRENCY_ICON_ID = 930;

    public TabShop tabShop;

    public int id;

    public Template.ItemTemplate temp;

    public boolean isNew;

    public boolean buyOnce;

    public List<Item.ItemOption> options;

    /**
     * Item ID dùng để thanh toán (190=Vàng, 77=Ngọc xanh, 861=Hồng ngọc,
     * 360=Capsule Bang, 1849=Điểm nạp, 1850=Điểm săn boss, hoặc item trong hành trang).
     * {@code null} khi dùng cho shop học kỹ năng ({@code shop_type = 1}).
     */
    public Integer currencyItemId;

    public long cost;

    public int quantity = 1;

    public ItemShop() {
        this.options = new ArrayList<>();
    }

    public ItemShop(ItemShop itemShop) {
        this.options = new ArrayList<>();
        this.tabShop = itemShop.tabShop;
        this.id = itemShop.id;
        this.temp = itemShop.temp;
        this.isNew = itemShop.isNew;
        this.buyOnce = itemShop.buyOnce;
        this.currencyItemId = itemShop.currencyItemId;
        this.cost = itemShop.cost;
        this.quantity = itemShop.quantity;
        for (Item.ItemOption io : itemShop.options) {
            this.options.add(new Item.ItemOption(io));
        }
    }

    /**
     * Tra trực tiếp {@code iconID} từ {@code item_template} của {@link #currencyItemId}
     * (không bao giờ tra ngược {@code getItemIdByIcon}).
     */
    public short getCurrencyIconId() {
        if (this.currencyItemId == null) {
            return DEFAULT_CURRENCY_ICON_ID;
        }
        Template.ItemTemplate tpl = ItemService.gI().getTemplate(this.currencyItemId.shortValue());
        return (tpl != null && tpl.iconID > 0) ? tpl.iconID : DEFAULT_CURRENCY_ICON_ID;
    }

    public void dispose() {
        this.tabShop = null;
        this.temp = null;
        if (this.options != null) {
            for (Item.ItemOption io : this.options) {
                io.dispose();
            }
            this.options.clear();
        }
        this.options = null;
    }

    public byte getLevelSkill() {
        String[] subName = temp.name.split("");
        return Byte.parseByte(subName[subName.length - 1]);
    }
}
