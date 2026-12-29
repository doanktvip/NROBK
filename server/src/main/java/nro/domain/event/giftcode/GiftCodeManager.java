package nro.domain.event.giftcode;

import org.slf4j.LoggerFactory;
import nro.db.repository.common.GiftCodeRepository;
import nro.domain.player.system.GiftCode;
import nro.domain.player.Player;
import nro.domain.world.npc.NpcService;
import nro.domain.common.Service;
import java.util.ArrayList;
import nro.domain.item.InventoryService;

public class GiftCodeManager {

    public String name;
    public final ArrayList<GiftCode> listGiftCode = new ArrayList<>();

    private static GiftCodeManager instance;

    public static GiftCodeManager gI() {
        if (instance == null) {
            instance = new GiftCodeManager();
        }
        return instance;
    }

    public GiftCode findByCode(String code) {
        if (code == null || code.isEmpty()) {
            return null;
        }
        for (GiftCode giftCode : listGiftCode) {
            if (giftCode != null && code.equals(giftCode.code)) {
                return giftCode;
            }
        }
        return null;
    }

    /**
     * Chỉ đếm các phần thưởng là vật phẩm thật ({@code itemId >= 0}),
     * bỏ qua 6 ID tiền tệ âm ({@code -1..-6}) để không chặn người chơi khi đầy hành trang.
     */
    public static int countRequiredBagSlots(GiftCode giftCode) {
        if (giftCode == null || giftCode.detail == null || giftCode.detail.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Integer itemId : giftCode.detail.keySet()) {
            if (itemId != null && itemId >= 0) {
                count++;
            }
        }
        return count;
    }

    public GiftCode checkUseGiftCode(Player player, String code) {
        if (player == null || player.inventory == null || code == null) {
            return null;
        }
        GiftCode giftCode = findByCode(code);
        if (giftCode == null) {
            return null;
        }
        synchronized (player.inventory) {
            synchronized (giftCode) {
                if (giftCode.timeCode()) {
                    Service.gI().sendThongBaoOK(player, "Code đã hết hạn");
                    return null;
                }
                if (giftCode.countLeft != -1 && giftCode.countLeft <= 0) {
                    Service.gI().sendThongBaoOK(player, "Giftcode đã hết");
                    return null;
                }
                if (giftCode.isUsedGiftCode(player)) {
                    Service.gI().sendThongBaoOK(player, "Tham lam!");
                    return null;
                }
                int requiredBagSlots = countRequiredBagSlots(giftCode);
                if (requiredBagSlots > 0 && InventoryService.gI().getCountEmptyBag(player) < requiredBagSlots) {
                    Service.gI().sendThongBaoOK(player, "Cần tối thiểu " + requiredBagSlots + " ô hành trang trống");
                    return null;
                }
                if (giftCode.countLeft != -1) {
                    try {
                        if (!GiftCodeRepository.decrementCountLeftAtomic(giftCode.id)) {
                            giftCode.countLeft = 0;
                            Service.gI().sendThongBaoOK(player, "Giftcode đã hết");
                            return null;
                        }
                        giftCode.countLeft = Math.max(0, giftCode.countLeft - 1);
                    } catch (Exception e) {
                        LoggerFactory.getLogger(GiftCodeManager.class).error("Atomic giftcode decrement failed for id=" + giftCode.id, e);
                        Service.gI().sendThongBaoOK(player, "Không thể sử dụng Giftcode lúc này, vui lòng thử lại");
                        return null;
                    }
                }
                player.giftCode.add(code);
                return giftCode;
            }
        }
    }

    public void updateGiftCode(GiftCode giftcode) {
        try {
            GiftCodeRepository.updateCountLeft(giftcode.id, giftcode.countLeft);
        } catch (Exception e) {
            LoggerFactory.getLogger(GiftCodeManager.class).error("Unhandled exception", e);
        }
    }

    public void checkInfomationGiftCode(Player p) {
        StringBuilder sb = new StringBuilder();
        for (GiftCode giftCode : listGiftCode) {
            sb.append("Code: ").append(giftCode.code).append(", Số lượng còn lại: ").append(giftCode.countLeft).append("\b")
                    .append("Ngày tạo: ")
                    .append(giftCode.datecreate).append(", Ngày hết hạn: ").append(giftCode.dateexpired)
                    .append("\n");
        }
        sb.deleteCharAt(sb.length() - 1);
        NpcService.gI().createTutorial(p, 5073, sb.toString());
    }

}