package nro.db.codec;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nro.app.Manager;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.system.Template;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ItemJsonCodecTest {

    private List<Template.ItemTemplate> savedItems;
    private Map<Integer, Template.ItemTemplate> savedItemMap;
    private List<Template.ItemOptionTemplate> savedOptions;
    private Map<Integer, Template.ItemOptionTemplate> savedOptionMap;

    @BeforeEach
    void snapshot() {
        savedItems = new ArrayList<>(Manager.ITEM_TEMPLATES);
        savedItemMap = new HashMap<>(Manager.ITEM_TEMPLATE_MAP);
        savedOptions = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        savedOptionMap = new HashMap<>(Manager.ITEM_OPTION_TEMPLATE_MAP);

        Template.ItemTemplate ao = new Template.ItemTemplate();
        ao.id = 0;
        ao.type = 0;
        ao.gender = 0;
        ao.name = "Áo vải 3 lỗ";
        Manager.ITEM_TEMPLATES.add(ao);
        Manager.ITEM_TEMPLATE_MAP.put(0, ao);

        Template.ItemOptionTemplate opt47 = new Template.ItemOptionTemplate();
        opt47.id = 47;
        opt47.name = "Giáp +#";
        Manager.ITEM_OPTION_TEMPLATES.add(opt47);
        Manager.ITEM_OPTION_TEMPLATE_MAP.put(47, opt47);
    }

    @AfterEach
    void restore() {
        Manager.ITEM_TEMPLATES.clear();
        Manager.ITEM_TEMPLATES.addAll(savedItems);
        Manager.ITEM_TEMPLATE_MAP.clear();
        Manager.ITEM_TEMPLATE_MAP.putAll(savedItemMap);
        Manager.ITEM_OPTION_TEMPLATES.clear();
        Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptions);
        Manager.ITEM_OPTION_TEMPLATE_MAP.clear();
        Manager.ITEM_OPTION_TEMPLATE_MAP.putAll(savedOptionMap);
    }

    @Test
    void serializeProducesCleanJsonWithoutDoubleEscapingAndFiltersEmptySlotsWhenRequested() {
        Item ao = ItemService.gI().createNewItem((short) 0, 1);
        ao.itemOptions.add(new Item.ItemOption(47, 2));
        ao.createTime = 1798565522119L;

        Item empty = ItemService.gI().createItemNull();
        empty.createTime = 1798565522119L;

        List<Item> list = List.of(empty, ao, empty);

        // 1. includeEmptySlots = false (lucky_round / daban) -> chỉ giữ item thật, không có -1
        String compactJson = ItemJsonCodec.serializeItemList(list, false);
        assertEquals("[[0,1,[[47,2]],1798565522119]]", compactJson);
        assertFalse(compactJson.contains("\\\""), "JSON mới không được double-escape dấu ngoặc kép");

        // 2. Chỉ có ô trống với includeEmptySlots = false -> []
        assertEquals("[]", ItemJsonCodec.serializeItemList(List.of(empty, empty), false));

        // 3. preserveSlots = true (bag/box/body/box_caitrang) -> giữ đúng 3 slot với null cho ô trống
        String fixedJson = ItemJsonCodec.serializeItemList(list, true);
        assertEquals("[null,[0,1,[[47,2]],1798565522119],null]", fixedJson);
    }

    @Test
    void parseReadsCleanJsonForBothFixedAndCompactLists() {
        String cleanJson = "[null,[0,1,[[47,2]],1798565522119],null]";

        // Giữ ô trống (kiểu bag/box/body/box_caitrang)
        List<Item> withEmpty = ItemJsonCodec.parseItemList(cleanJson, true, false, 0);
        assertEquals(3, withEmpty.size());
        assertFalse(withEmpty.get(0).isNotNullItem());
        assertTrue(withEmpty.get(1).isNotNullItem());
        assertFalse(withEmpty.get(2).isNotNullItem());
        assertEquals(0, withEmpty.get(1).template.id);
        assertEquals(1, withEmpty.get(1).quantity);
        assertEquals(1, withEmpty.get(1).itemOptions.size());
        assertEquals(47, withEmpty.get(1).itemOptions.get(0).optionTemplate.id);
        assertEquals(2, withEmpty.get(1).itemOptions.get(0).param);
        assertEquals(1798565522119L, withEmpty.get(1).createTime);

        // Lọc bỏ ô trống (kiểu lucky_round/daban)
        List<Item> compact = ItemJsonCodec.parseItemList(cleanJson, false, false, 20);
        assertEquals(1, compact.size());
        assertEquals(0, compact.get(0).template.id);
        assertEquals(47, compact.get(0).itemOptions.get(0).optionTemplate.id);
        assertEquals(2, compact.get(0).itemOptions.get(0).param);
    }
}
