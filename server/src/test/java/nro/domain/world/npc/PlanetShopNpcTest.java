package nro.domain.world.npc;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import nro.domain.world.npc.scripts.Appule;
import nro.domain.world.npc.scripts.Bulma;
import nro.domain.world.npc.scripts.Dende;
import org.junit.jupiter.api.Test;

class PlanetShopNpcTest {

    private static Zone createTestZone(int mapId) {
        Map map = new Map(mapId, "TestMap-" + mapId, (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                new int[0][0], new int[0], 0, 10, new ArrayList<>());
        return new Zone(map, 0, 10);
    }

    private static Player createPlayerAt(byte gender, int mapId) {
        Player player = new Player();
        player.gender = gender;
        player.zone = createTestZone(mapId);
        player.location.x = 200;
        player.location.y = 200;
        return player;
    }

    @Test
    void matchingGenderWithEmptySoldItemsShowsSingleShopButtonOnVillageAndSupermarket() {
        // Làng khởi đầu: Aru (0), Mori (7), Kakarot (14)
        Player tdVillage = createPlayerAt(ConstPlayer.TRAI_DAT, 0);
        Bulma bulmaVillage = new Bulma(0, 1, 200, 200, ConstNpc.BUNMA, 0);
        bulmaVillage.openBaseMenu(tdVillage);
        assertNotNull(tdVillage.idMark.getActiveMenu());
        assertEquals(1, tdVillage.idMark.getActiveMenu().size());

        Player nmVillage = createPlayerAt(ConstPlayer.NAMEC, 7);
        Dende dendeVillage = new Dende(7, 1, 200, 200, ConstNpc.DENDE, 0);
        dendeVillage.openBaseMenu(nmVillage);
        assertNotNull(nmVillage.idMark.getActiveMenu());
        assertEquals(1, nmVillage.idMark.getActiveMenu().size());

        Player xdVillage = createPlayerAt(ConstPlayer.XAYDA, 14);
        Appule appuleVillage = new Appule(14, 1, 200, 200, ConstNpc.APPULE, 0);
        appuleVillage.openBaseMenu(xdVillage);
        assertNotNull(xdVillage.idMark.getActiveMenu());
        assertEquals(1, xdVillage.idMark.getActiveMenu().size());

        // Siêu Thị (mapId = 84)
        Player tdMarket = createPlayerAt(ConstPlayer.TRAI_DAT, 84);
        Bulma bulmaMarket = new Bulma(84, 1, 200, 200, ConstNpc.BUNMA, 0);
        bulmaMarket.openBaseMenu(tdMarket);
        assertNotNull(tdMarket.idMark.getActiveMenu());
        assertEquals(1, tdMarket.idMark.getActiveMenu().size());

        Player nmMarket = createPlayerAt(ConstPlayer.NAMEC, 84);
        Dende dendeMarket = new Dende(84, 1, 200, 200, ConstNpc.DENDE, 0);
        dendeMarket.openBaseMenu(nmMarket);
        assertNotNull(nmMarket.idMark.getActiveMenu());
        assertEquals(1, nmMarket.idMark.getActiveMenu().size());

        Player xdMarket = createPlayerAt(ConstPlayer.XAYDA, 84);
        Appule appuleMarket = new Appule(84, 1, 200, 200, ConstNpc.APPULE, 0);
        appuleMarket.openBaseMenu(xdMarket);
        assertNotNull(xdMarket.idMark.getActiveMenu());
        assertEquals(1, xdMarket.idMark.getActiveMenu().size());
    }

    @Test
    void matchingGenderWithSoldItemsShowsTwoButtons() {
        Player player = createPlayerAt(ConstPlayer.TRAI_DAT, 0);
        player.inventory.itemsDaBan.add(new Item());

        Bulma bulma = new Bulma(0, 1, 200, 200, ConstNpc.BUNMA, 0);
        bulma.openBaseMenu(player);

        ActiveMenu menu = player.idMark.getActiveMenu();
        assertNotNull(menu);
        assertEquals(2, menu.size(), "Có vật phẩm đã bán phải hiện 2 nút: Cửa hàng & Mua lại");
    }

    @Test
    void wrongGenderDoesNotAttachShopActiveMenu() {
        // Trái Đất bấm Dende
        Player td = createPlayerAt(ConstPlayer.TRAI_DAT, 7);
        new Dende(7, 1, 200, 200, ConstNpc.DENDE, 0).openBaseMenu(td);
        assertNull(td.idMark.getActiveMenu(), "Trái Đất không được mở shop Dende");

        // Namek bấm Appule
        Player nm = createPlayerAt(ConstPlayer.NAMEC, 14);
        new Appule(14, 1, 200, 200, ConstNpc.APPULE, 0).openBaseMenu(nm);
        assertNull(nm.idMark.getActiveMenu(), "Namek không được mở shop Appule");

        // Xayda bấm Bulma
        Player xd = createPlayerAt(ConstPlayer.XAYDA, 0);
        new Bulma(0, 1, 200, 200, ConstNpc.BUNMA, 0).openBaseMenu(xd);
        assertNull(xd.idMark.getActiveMenu(), "Xayda không được mở shop Bulma");
    }

    @Test
    void dendeIgnoresIdNrnmOnBothVillageAndSupermarket() {
        // Làng Mori (map 7) khi đang giữ Ngọc Rồng Namek
        Player nmVillage = createPlayerAt(ConstPlayer.NAMEC, 7);
        nmVillage.idNRNM = 353;
        new Dende(7, 1, 200, 200, ConstNpc.DENDE, 0).openBaseMenu(nmVillage);
        assertNotNull(nmVillage.idMark.getActiveMenu(), "Dende ở Làng Mori vẫn phải mở shop bình thường");
        assertEquals(1, nmVillage.idMark.getActiveMenu().size());

        // Siêu Thị (map 84) khi đang giữ Ngọc Rồng Namek và có vật phẩm đã bán
        Player nmMarket = createPlayerAt(ConstPlayer.NAMEC, 84);
        nmMarket.idNRNM = 353;
        nmMarket.inventory.itemsDaBan.add(new Item());
        new Dende(84, 1, 200, 200, ConstNpc.DENDE, 0).openBaseMenu(nmMarket);
        assertNotNull(nmMarket.idMark.getActiveMenu(), "Dende ở Siêu Thị vẫn phải mở shop bình thường");
        assertEquals(2, nmMarket.idMark.getActiveMenu().size());
    }
}
