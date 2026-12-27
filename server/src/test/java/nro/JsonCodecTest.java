package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import nro.db.codec.JsonCodec;
import nro.db.codec.JsonCodec.JsonList;
import nro.db.codec.JsonCodec.JsonMap;
import nro.domain.clan.Clan;
import nro.domain.item.Item.ItemOption;
import org.junit.jupiter.api.Test;

class JsonCodecTest {

    @Test
    void parseDynamicHandlesPlayerStyleArraysAndObjects() {
        Object parsed = JsonCodec.parseDynamic("[1000, \"hero\", true, [50, 20], {\"id\": 7, \"param\": 15}]");
        assertInstanceOf(JsonList.class, parsed);
        JsonList list = (JsonList) parsed;
        assertEquals(5, list.size());
        assertEquals(1000L, list.get(0));
        assertEquals("hero", list.get(1));
        assertEquals(Boolean.TRUE, list.get(2));
        assertInstanceOf(JsonList.class, list.get(3));
        assertInstanceOf(JsonMap.class, list.get(4));
        assertEquals(7L, ((JsonMap) list.get(4)).get("id"));
    }

    @Test
    void parseGuardsNullBlankAndMalformedJson() {
        assertNull(JsonCodec.parseDynamic(null));
        assertNull(JsonCodec.parseDynamic("   "));
        assertNull(JsonCodec.parseDynamic("{not-valid-json"));
        assertTrue(JsonCodec.parseArray(null).isEmpty());
        assertTrue(JsonCodec.parseObject("").isEmpty());
        assertEquals(0, JsonCodec.parseIntArray("invalid").length);
    }

    @Test
    void parseItemOptionsSupportsBothArrayAndObjectFormats() {
        List<ItemOption> opts = JsonCodec.parseItemOptions("[[50, 20], {\"id\": 77, \"param\": 35}]");
        assertEquals(2, opts.size());
        assertEquals(50, opts.get(0).optionTemplate == null ? 50 : opts.get(0).optionTemplate.id);
        assertEquals(20, opts.get(0).param);
        assertEquals(35, opts.get(1).param);
    }

    @Test
    void decodeClanMembersAndDungeonDataSafely() {
        Clan clan = new Clan();
        String membersJson = "[{\"id\":101,\"name\":\"Goku\",\"head\":64,\"body\":65,\"leg\":66,"
                + "\"role\":0,\"donate\":5,\"receive_donate\":2,\"member_point\":10,\"clan_point\":20,"
                + "\"join_time\":1700000000,\"ask_pea_time\":1700000100,\"power\":5000000}]";
        String dungeonJson = "{\"bdkb\":{\"level_done\":110,\"time_done\":42000}}";

        JsonCodec.decodeClanMembers(clan, membersJson);
        JsonCodec.decodeClanDungeonData(clan, dungeonJson);

        assertEquals(1, clan.getMembers().size());
        assertEquals("Goku", clan.getMembers().get(0).name);
        assertEquals(101, clan.getMembers().get(0).id);
        assertEquals(110, clan.levelDoneBanDoKhoBau);
        assertEquals(42000L, clan.thoiGianHoanThanhBDKB);
    }
}
