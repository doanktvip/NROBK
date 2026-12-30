package nro.domain.event.giftcode;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import nro.db.codec.PlayerLoader;
import nro.db.codec.PlayerSaver;
import nro.domain.player.AccountFeatureService;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.player.system.GiftCode;
import nro.domain.task.SubTaskMain;
import nro.domain.task.TaskMain;
import org.junit.jupiter.api.Test;

class GiftCodeCurrencyAndHomeNpcTest {

    @Test
    void giftCodeServiceCreditsAllSixNegativeCurrenciesAndFormatsLabels() {
        Player player = new Player();
        GiftCode gc = new GiftCode();
        gc.code = "TEST6CUR";
        gc.detail.put(-1, 500_000);  // Vàng
        gc.detail.put(-2, 1_000);    // Ngọc xanh
        gc.detail.put(-3, 2_500);    // Hồng ngọc
        gc.detail.put(-4, 15);       // Capsule bang
        gc.detail.put(-5, 300);      // Điểm nạp
        gc.detail.put(-6, 45);       // Điểm săn Boss

        String summary = GiftCodeService.gI().applyGiftRewards(player, gc);

        assertEquals(500_000L, player.inventory.gold);
        assertEquals(1_000, player.inventory.gem);
        assertEquals(2_500, player.inventory.ruby);
        assertEquals(15, player.inventory.capsuleBang);
        assertEquals(300, player.inventory.diemNap);
        assertEquals(45, player.inventory.diemSanBoss);

        assertTrue(summary.contains("500000 vàng"));
        assertTrue(summary.contains("1000 ngọc xanh"));
        assertTrue(summary.contains("2500 hồng ngọc"));
        assertFalse(summary.contains("ngọc khóa"), "Phải hiển thị 'hồng ngọc' thay cho 'ngọc khóa'");
        assertTrue(summary.contains("15 capsule bang"));
        assertTrue(summary.contains("300 điểm nạp"));
        assertTrue(summary.contains("45 điểm săn Boss"));
    }

    @Test
    void giftCodeManagerIgnoresNegativeCurrencyIdsWhenCountingEmptyBagSlots() {
        GiftCode currencyOnly = new GiftCode();
        currencyOnly.detail.put(-1, 100_000);
        currencyOnly.detail.put(-2, 100);
        currencyOnly.detail.put(-3, 200);
        currencyOnly.detail.put(-4, 5);
        currencyOnly.detail.put(-5, 10);
        currencyOnly.detail.put(-6, 20);
        assertEquals(0, GiftCodeManager.countRequiredBagSlots(currencyOnly),
                "Giftcode chỉ tặng 6 loại tiền tệ âm không được yêu cầu ô hành trang trống");

        GiftCode mixed = new GiftCode();
        mixed.detail.put(-1, 100_000);
        mixed.detail.put(-3, 500);
        mixed.detail.put(457, 10);
        mixed.detail.put(381, 5);
        assertEquals(2, GiftCodeManager.countRequiredBagSlots(mixed),
                "Chỉ đếm vật phẩm thật (itemId >= 0)");
    }

    @Test
    void dataInventoryUsesSixKeyJsonObjectRoundTrip() {
        Inventory inv = new Inventory();
        inv.gold = 123_456L;
        inv.gem = 500;
        inv.ruby = 250;
        inv.addCapsuleBang(12);
        inv.addDiemNap(450);
        inv.addDiemSanBoss(88);

        JsonObject saved = PlayerSaver.buildDataInventoryObject(inv);
        assertEquals(7, saved.size());
        assertEquals(123_456L, saved.get("gold").getAsLong());
        assertEquals(Inventory.DEFAULT_LIMIT_GOLD, saved.get("limitGold").getAsLong());
        assertEquals(500, saved.get("gem").getAsInt());
        assertEquals(250, saved.get("ruby").getAsInt());
        assertEquals(12, saved.get("capsuleBang").getAsInt());
        assertEquals(450, saved.get("diemNap").getAsInt());
        assertEquals(88, saved.get("diemSanBoss").getAsInt());
        assertFalse(saved.has("coupon"));
        assertFalse(saved.has("event"));

        Inventory reloaded = new Inventory();
        PlayerLoader.applyDataInventory(reloaded, saved);
        assertEquals(123_456L, reloaded.gold);
        assertEquals(500, reloaded.gem);
        assertEquals(250, reloaded.ruby);
        assertEquals(12, reloaded.capsuleBang);
        assertEquals(450, reloaded.diemNap);
        assertEquals(88, reloaded.diemSanBoss);
    }

    @Test
    void freeMembershipRequiresCompletingConfiguredTask() {
        Player player = new Player();
        assertFalse(AccountFeatureService.hasCompletedFreeMembershipTask(player, 24), "Chưa có taskMain -> chưa đạt");

        TaskMain task24 = new TaskMain();
        task24.id = 24;
        player.playerTask.taskMain = task24;
        assertFalse(AccountFeatureService.hasCompletedFreeMembershipTask(player, 24), "Đang làm NV 24 (id == 24) -> chưa đạt");
        assertTrue(AccountFeatureService.hasCompletedFreeMembershipTask(player, 10), "Đã vượt qua NV 10 -> đạt nếu mốc là 10");
        assertFalse(AccountFeatureService.hasCompletedFreeMembershipTask(player, 0), "Mốc <= 0 (đang tắt) -> luôn false");

        task24.id = 25;
        assertTrue(AccountFeatureService.hasCompletedFreeMembershipTask(player, 24), "Đã qua NV 24 (id > 24) -> đạt mở thành viên miễn phí");

        TaskMain finalTask = new TaskMain();
        finalTask.id = 44;
        finalTask.subTasks.add(new SubTaskMain());
        finalTask.index = 0;
        player.playerTask.taskMain = finalTask;
        assertFalse(AccountFeatureService.hasCompletedFreeMembershipTask(player, 44), "Đang làm bước cuối của NV cuối -> chưa đạt");
        finalTask.index = 1;
        assertTrue(AccountFeatureService.hasCompletedFreeMembershipTask(player, 44), "Đã xong hết subTask của NV cuối -> đạt");
    }
}
