package nro.protocol;

import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.data.model.MapMobSpawn;
import nro.data.model.MapNpcSpawn;
import nro.data.model.MapTemplate;
import nro.data.model.MapWaypoint;
import nro.data.model.NpcTemplate;
import nro.domain.player.BodyEquipment;
import nro.domain.player.Player;
import nro.domain.player.PlayerCurrency;
import nro.domain.player.PlayerLocation;
import nro.domain.player.PlayerStats;
import nro.domain.world.WorldManager;
import nro.domain.world.Zone;
import nro.network.Message;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapPresenterTest {

    @Test
    void myStatsUsesIntForReadLongFieldsAndLongForTiemNang() throws IOException {
        MapPresenter presenter = new MapPresenter(new DataRegistry(DataSnapshot.empty()));
        PlayerStats stats = new PlayerStats(
                (byte) 1, 5_000_000_000L, 9_876_543_210L, (short) 1000, (short) 1000,
                3_000_000_000L, 400_000L, 25_000L, 300L, (byte) 5, (byte) 0, 0,
                2_500_000_000L, 350_000L
        );
        Player player = samplePlayer(stats);

        byte[] payload;
        try (Message out = presenter.buildMyStatsMessage(player)) {
            assertEquals((byte) -42, out.command());
            payload = out.getData();
        }

        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
            assertEquals(Integer.MAX_VALUE, in.readInt()); // hpg clamped
            assertEquals(400_000, in.readInt());           // mpg
            assertEquals(25_000, in.readInt());            // dameg
            assertEquals(Integer.MAX_VALUE, in.readInt()); // hpFull clamped
            assertEquals(400_000, in.readInt());           // mpFull
            assertEquals(Integer.MAX_VALUE, in.readInt()); // hp clamped
            assertEquals(350_000, in.readInt());           // mp
            assertEquals(6, in.readByte());                // speed
            assertEquals(20, in.readByte());               // hpFrom1000TiemNang
            assertEquals(20, in.readByte());               // mpFrom1000TiemNang
            assertEquals(1, in.readByte());                // damFrom1000TiemNang
            assertEquals(25_000, in.readInt());            // damFull
            assertEquals(300, in.readInt());               // defFull
            assertEquals(5, in.readByte());                // critFull
            assertEquals(9_876_543_210L, in.readLong());   // tiemNang (still 8-byte long!)
            assertEquals(1000, in.readShort());            // expForOneAdd
            assertEquals(300, in.readInt());               // defGoc
            assertEquals(5, in.readByte());                // critGoc
            assertEquals(0, in.available());
        }
    }

    @Test
    void taskMainMatchesControllerCase40ExactByteOrder() throws IOException {
        MapPresenter presenter = new MapPresenter(new DataRegistry(DataSnapshot.empty()));
        Player player = samplePlayer(PlayerStats.defaultForGender(0));

        byte[] payload;
        try (Message out = presenter.buildTaskMainMessage(player)) {
            assertEquals((byte) 40, out.command());
            payload = out.getData();
        }

        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
            assertEquals(2, in.readShort());                             // taskId
            assertEquals(0, in.readByte());                              // subIndex
            assertEquals("Nhiệm vụ tân thủ", in.readUTF());              // name
            assertEquals("Khám phá thế giới Ngọc Rồng", in.readUTF());   // detail
            assertEquals(1, in.readByte());                              // subCount
            assertEquals("Di chuyển và làm quen bản đồ", in.readUTF());  // subName
            assertEquals(-1, in.readByte());                             // npcId
            assertEquals(21, in.readShort());                            // mapId
            assertEquals("", in.readUTF());                              // subDetail
            assertEquals(0, in.readShort());                             // count
            assertEquals(1, in.readShort());                             // maxCount[0]
            assertEquals(0, in.available());
        }
    }

    @Test
    void mapInfoAndPlayerAddUseIntForHpWhenIsReadIntEnabled() throws IOException {
        MapTemplate map = new MapTemplate(
                21, "Nhà Gôhan", 2, 15, 0, 0, 1, 1, 1, 3, true, null, List.of(), List.of(), List.of()
        );
        MapWaypoint wp = new MapWaypoint(1, 21, "Làng Aru", 0, 300, 40, 360, true, false, 0, 100, 336, true, null, 1);
        MapMobSpawn mob = new MapMobSpawn(10, 21, 1, 3, 500L, null, 0, 0, "normal", null, 250, 336, null, true, 1);
        MapNpcSpawn npc = new MapNpcSpawn(20, 21, 0, 120, 336, true, null, 1);
        NpcTemplate npcTpl = new NpcTemplate(0, "Ông Gôhan", 1, 2, 3, 1, 99, null, "character", "global", null, null);

        DataSnapshot snapshot = DataSnapshot.assemble(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(),
                List.of(map), List.of(wp), List.of(mob), List.of(npc), List.of(), List.of(npcTpl)
        );
        DataRegistry registry = new DataRegistry(snapshot);
        MapPresenter presenter = new MapPresenter(registry);
        WorldManager world = new WorldManager(snapshot);
        Player player = samplePlayer(PlayerStats.defaultForGender(0));
        Zone zone = world.enterMap(player, 21, 300, 336).orElseThrow();

        // 1. Verify -24 mapInfo mob hp/maxHp are 4-byte ints
        byte[] mapPayload;
        try (Message out = presenter.buildMapInfoMessage(player, zone)) {
            assertEquals((byte) -24, out.command());
            mapPayload = out.getData();
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(mapPayload))) {
            assertEquals(21, in.readUnsignedByte());
            assertEquals(0, in.readByte());
            assertEquals(1, in.readByte());
            assertEquals(1, in.readByte());
            assertEquals(0, in.readByte());
            assertEquals("Nhà Gôhan", in.readUTF());
            assertEquals(0, in.readByte());
            assertEquals(300, in.readShort());
            assertEquals(336, in.readShort());
            // 1 waypoint
            assertEquals(1, in.readByte());
            assertEquals(0, in.readShort());
            assertEquals(300, in.readShort());
            assertEquals(40, in.readShort());
            assertEquals(360, in.readShort());
            assertTrue(in.readBoolean());
            assertFalse(in.readBoolean());
            assertEquals("Làng Aru", in.readUTF());
            // 1 mob
            assertEquals(1, in.readByte());
            for (int i = 0; i < 5; i++) {
                assertFalse(in.readBoolean());
            }
            assertEquals(1, in.readByte());      // mobId
            assertEquals(0, in.readByte());      // sys
            assertEquals(500, in.readInt());     // hp (4-byte int)
            assertEquals(3, in.readByte());      // level
            assertEquals(500, in.readInt());     // maxHp (4-byte int)
            assertEquals(250, in.readShort());   // x
            assertEquals(336, in.readShort());   // y
            assertEquals(5, in.readByte());      // status
            assertEquals(0, in.readByte());      // lvMob
            assertFalse(in.readBoolean());       // isBoss
            assertEquals(0, in.readByte());      // reserved
            // 1 NPC
            assertEquals(1, in.readByte());
            assertEquals(1, in.readByte());      // status
            assertEquals(120, in.readShort());   // x
            assertEquals(336, in.readShort());   // y
            assertEquals(0, in.readByte());      // npcId
            assertEquals(99, in.readShort());    // avatar
            assertEquals(0, in.readByte());      // itemMaps
            assertEquals(0, in.readShort());     // bgItems
            assertEquals(0, in.readShort());     // effItems
            assertEquals(1, in.readByte());      // bgType
            assertEquals(0, in.readByte());      // teleport
            assertEquals(0, in.readByte());      // isMapDouble
            assertEquals(0, in.available());
        }

        // 2. Verify -5 playerAdd hp/hpFull are 4-byte ints
        byte[] addPayload;
        try (Message out = presenter.buildPlayerAddMessage(player)) {
            assertEquals((byte) -5, out.command());
            addPayload = out.getData();
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(addPayload))) {
            assertEquals(1001, in.readInt());    // id
            assertEquals(-1, in.readInt());      // clanId
            assertEquals(0, in.readByte());      // level
            assertFalse(in.readBoolean());       // invisible
            assertEquals(0, in.readByte());      // typePk
            assertEquals(0, in.readByte());      // nClass
            assertEquals(0, in.readByte());      // gender
            assertEquals(64, in.readShort());    // head
            assertEquals("goku01", in.readUTF());
            assertEquals(200, in.readInt());     // hp (4-byte int)
            assertEquals(200, in.readInt());     // hpFull (4-byte int)
            assertEquals(-1, in.readShort());    // body
            assertEquals(-1, in.readShort());    // leg
            assertEquals(-1, in.readByte());     // flagBag
            assertEquals(-1, in.readByte());
            assertEquals(300, in.readShort());   // x
            assertEquals(336, in.readShort());   // y
            assertEquals(0, in.readShort());     // eff5BuffHp
            assertEquals(0, in.readShort());     // eff5BuffMp
            assertEquals(0, in.readByte());      // vEff
            assertEquals(0, in.readByte());      // isMonkey
            assertEquals(-1, in.readShort());    // mountId
            assertEquals(0, in.readByte());      // cFlag
            assertEquals(0, in.readByte());      // aura
            assertEquals(0, in.readByte());      // setEff
            assertEquals(0, in.available());
        }
    }

    private static Player samplePlayer(PlayerStats stats) {
        return new Player(
                1001, 1, "goku01", 64, 0, -1, 2, 0,
                new PlayerLocation(21, 300, 336),
                stats,
                PlayerCurrency.defaultNew(),
                new BodyEquipment()
        );
    }
}
