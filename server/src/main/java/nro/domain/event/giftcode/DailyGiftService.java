package nro.domain.event.giftcode;

import nro.domain.player.Player;

public class DailyGiftService {

    public static boolean checkDailyGift(Player player, byte id) {
        for (DailyGiftData data : player.dailyLimit.dailyGiftData) {
            if (data.id == id && !data.daNhan) {
                return true;
            }
        }
        return false;
    }

    public static void updateDailyGift(Player player, byte id) {
        for (DailyGiftData data : player.dailyLimit.dailyGiftData) {
            if (data.id == id && !data.daNhan) {
                data.daNhan = true;
                break;
            }
        }
    }

    public static void addAndReset(Player player) {
        if (player.dailyLimit.dailyGiftData != null) {
            player.dailyLimit.dailyGiftData.clear();
        }
        for (byte i = 0; i < 2; i++) {
            DailyGiftData data = new DailyGiftData();
            data.id = i;
            data.daNhan = false;
            player.dailyLimit.dailyGiftData.add(data);
        }
    }

}
