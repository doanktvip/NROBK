package nro.protocol;

import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.data.model.TaskMainTemplate;
import nro.data.model.TaskSubTemplate;
import nro.domain.player.BodyEquipment;
import nro.domain.player.Player;
import nro.domain.player.PlayerCurrency;
import nro.domain.player.PlayerLocation;
import nro.domain.player.PlayerStats;
import nro.network.Message;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskSystemTest {

    @Test
    void formatsAllPlaceholdersByPlanet() {
        String template = "{elder}|{village}|{cliff_map}|{food_map}|{master}|{master_map}|{shop_npc}|"
                + "{map_500}|{mob_500}|{map_fly_600}|{mob_fly_600}|{map_1000}|{mob_1000}|"
                + "{mob_3000}|{map_12000}|{mob_12000}";

        assertEquals(
                "Ông Gôhan|Làng Aru|Vách núi Aru|Đồi hoa cúc|Quy Lão Kamê|Đảo Kamê|Bunma|"
                        + "Đồi hoa cúc|Khủng long|Thung lũng tre|Thằn lằn bay|Rừng nấm|Khủng long mẹ|"
                        + "Heo rừng|Rừng xương|Bulon",
                TaskTextFormatter.format(0, template)
        );
        assertEquals(
                "Ông Moori|Làng Mori|Vách núi Moori|Đồi nấm tím|Trưởng Lão Guru|Đảo Guru|Dende|"
                        + "Đồi nấm tím|Lợn lòi|Thị trấn Moori|Phi long|Thung lũng Namếc|Lợn lòi mẹ|"
                        + "Heo da xanh|Đảo Guru|Ukulele",
                TaskTextFormatter.format(1, template)
        );
        assertEquals(
                "Ông Paragus|Làng Kakarot|Vách núi Kakarot|Đồi hoang|Vua Vegeta|Vách núi đen|Appule|"
                        + "Đồi hoang|Quỷ đất|Làng Plant|Quỷ bay|Rừng nguyên sinh|Quỷ đất mẹ|"
                        + "Heo xayda|Vách núi đen|Quỷ mập",
                TaskTextFormatter.format(2, template)
        );
        assertEquals("#Chào Ông Moori!", TaskTextFormatter.format(1, "#Chào {elder}!"));
    }

    @Test
    void parsesByPlanetTargetJsonForGenderMapAndScalarValues() {
        TaskSubTemplate subNull = new TaskSubTemplate(1, 0, 0, "Bước 0", "#Chào", "MOVE_POINT", 1, null);
        assertEquals(-1, subNull.npcId(0));
        assertEquals(-1, subNull.mapId(0));

        TaskSubTemplate subByGender = new TaskSubTemplate(
                2, 0, 1, "Nhà {elder}", "Đi đến nhà {elder}", "ENTER_MAP", 1,
                "{\"npc_id\":{\"0\":0,\"1\":2,\"2\":1},\"map_id\":{\"0\":21,\"1\":22,\"2\":23}}"
        );
        assertEquals(0, subByGender.npcId(0));
        assertEquals(2, subByGender.npcId(1));
        assertEquals(1, subByGender.npcId(2));
        assertEquals(21, subByGender.mapId(0));
        assertEquals(22, subByGender.mapId(1));
        assertEquals(23, subByGender.mapId(2));

        TaskSubTemplate subScalarNpc = new TaskSubTemplate(
                4, 0, 3, "Mở rương", "Mở rương", "OPEN_BOX", 1,
                "{\"npc_id\":3,\"map_id\":{\"0\":21,\"1\":22,\"2\":23}}"
        );
        assertEquals(3, subScalarNpc.npcId(0));
        assertEquals(3, subScalarNpc.npcId(2));
        assertEquals(23, subScalarNpc.mapId(2));
    }

    @Test
    void buildsTaskPackets40And41And43AndStartMaps39To41() throws IOException {
        assertEquals(39, Player.defaultStartMapForGender(0));
        assertEquals(40, Player.defaultStartMapForGender(1));
        assertEquals(41, Player.defaultStartMapForGender(2));

        TaskMainTemplate main0 = new TaskMainTemplate(0, "MAIN_00_FIRST", "Nhiệm vụ đầu tiên", "Gặp {elder}", true, List.of());
        TaskSubTemplate sub1 = new TaskSubTemplate(
                2, 0, 1, "Đến nhà {elder}", "Tốt lắm! Hãy đi đến nhà {elder}.", "ENTER_MAP", 1,
                "{\"npc_id\":{\"0\":0,\"1\":2,\"2\":1},\"map_id\":{\"0\":21,\"1\":22,\"2\":23}}"
        );
        TaskSubTemplate sub0 = new TaskSubTemplate(
                1, 0, 0, "Di chuyển tới mũi tên", "#Chào mừng đến {village}!", "MOVE_POINT", 1, null
        );

        DataSnapshot snap = DataSnapshot.assemble(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(main0), List.of(sub1, sub0) // unsorted input -> sorted by step ASC
        );
        MapPresenter presenter = new MapPresenter(new DataRegistry(snap));

        Player player = new Player(
                1001, 1, "namek01", 9, 1, -1, 0, 0,
                new PlayerLocation(40, 100, 384),
                PlayerStats.defaultForGender(1),
                PlayerCurrency.defaultNew(),
                new BodyEquipment()
        );
        assertTrue(presenter.currentSubTaskHasPopupNotify(player));

        // cmd = 40 (taskMain)
        byte[] p40;
        try (Message m40 = presenter.buildTaskMainMessage(player)) {
            assertEquals((byte) 40, m40.command());
            p40 = m40.getData();
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(p40))) {
            assertEquals(0, in.readShort());
            assertEquals(0, in.readByte());
            assertEquals("Nhiệm vụ đầu tiên", in.readUTF());
            assertEquals("Gặp Ông Moori", in.readUTF());
            assertEquals(2, in.readByte());

            // step 0
            assertEquals("Di chuyển tới mũi tên", in.readUTF());
            assertEquals(-1, in.readByte());
            assertEquals(-1, in.readShort());
            assertEquals("#Chào mừng đến Làng Mori!", in.readUTF());

            // step 1
            assertEquals("Đến nhà Ông Moori", in.readUTF());
            assertEquals(2, in.readByte());
            assertEquals(22, in.readShort());
            assertEquals("Tốt lắm! Hãy đi đến nhà Ông Moori.", in.readUTF());

            assertEquals(0, in.readShort()); // current count
            assertEquals(1, in.readShort()); // maxCount[0]
            assertEquals(1, in.readShort()); // maxCount[1]
            assertEquals(0, in.available());
        }

        // cmd = 41 (nextSubTask)
        try (Message m41 = presenter.buildNextSubTaskMessage()) {
            assertEquals((byte) 41, m41.command());
            assertEquals(0, m41.getData().length);
        }

        // cmd = 43 (updateCountSubTask)
        try (Message m43 = presenter.buildUpdateCountSubTaskMessage(5)) {
            assertEquals((byte) 43, m43.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(m43.getData()))) {
                assertEquals(5, in.readShort());
                assertEquals(0, in.available());
            }
        }
    }
}
