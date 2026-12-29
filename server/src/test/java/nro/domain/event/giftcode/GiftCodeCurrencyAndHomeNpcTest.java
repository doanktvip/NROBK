package nro.domain.event.giftcode;

import static org.junit.jupiter.api.Assertions.*;

import nro.db.codec.JsonCodec.JsonList;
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
    void dataInventoryBackwardCompatibleWith5ElementsAndSaves8Elements() {
        // Mảng 5 phần tử cũ từ DB: [gold, gem, ruby, coupon, event]
        JsonList legacy5 = new JsonList();
        legacy5.add(123_456L);
        legacy5.add(500);
        legacy5.add(250);
        legacy5.add(10);
        legacy5.add(3);

        Inventory inv = new Inventory();
        PlayerLoader.applyDataInventory(inv, legacy5);

        assertEquals(123_456L, inv.gold);
        assertEquals(500, inv.gem);
        assertEquals(250, inv.ruby);
        assertEquals(10, inv.coupon);
        assertEquals(3, inv.event);
        assertEquals(0, inv.capsuleBang);
        assertEquals(0, inv.diemNap);
        assertEquals(0, inv.diemSanBoss);

        // Cộng 3 loại tiền tệ mới và serialize lại -> phải đủ 8 phần tử
        inv.addCapsuleBang(12);
        inv.addDiemNap(450);
        inv.addDiemSanBoss(88);

        JsonList saved8 = PlayerSaver.buildDataInventoryArray(inv);
        assertEquals(8, saved8.size());
        assertEquals(123_456L, ((Number) saved8.get(0)).longValue());
        assertEquals(500, ((Number) saved8.get(1)).intValue());
        assertEquals(250, ((Number) saved8.get(2)).intValue());
        assertEquals(10, ((Number) saved8.get(3)).intValue());
        assertEquals(3, ((Number) saved8.get(4)).intValue());
        assertEquals(12, ((Number) saved8.get(5)).intValue());
        assertEquals(450, ((Number) saved8.get(6)).intValue());
        assertEquals(88, ((Number) saved8.get(7)).intValue());

        // Đọc lại mảng 8 phần tử phải khớp 100%
        Inventory reloaded = new Inventory();
        PlayerLoader.applyDataInventory(reloaded, saved8);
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
