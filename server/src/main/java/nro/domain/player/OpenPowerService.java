package nro.domain.player;

import nro.app.Manager;
import nro.domain.common.Service;
import nro.domain.item.ItemTime;
import nro.domain.item.ItemTimeService;

/**
 *
 * @author By Mr Blue
 *
 */
public class OpenPowerService {

    public static final int COST_SPEED_OPEN_LIMIT_POWER = 50000000;

    private static OpenPowerService i;

    private OpenPowerService() {
    }

    public static OpenPowerService gI() {
        if (i == null) {
            i = new OpenPowerService();
        }
        return i;
    }

    public static byte getMaxPowerLimitLevel() {
        if (!Manager.POWER_LIMITS.isEmpty()) {
            return (byte) (Manager.POWER_LIMITS.size() - 1);
        }
        return NPoint.MAX_LIMIT;
    }

    public boolean openPowerBasic(Player player) {
        byte curLimit = player.nPoint.limitPower;
        if (curLimit < getMaxPowerLimitLevel()) {
            if (!player.itemTime.hasSystemTimer(ItemTime.SYS_OPEN_POWER) && player.nPoint.canOpenPower()) {
                player.itemTime.setSystemTimer(ItemTime.SYS_OPEN_POWER, ItemTime.TIME_OPEN_POWER);
                ItemTimeService.gI().sendAllItemTime(player);
                return true;
            } else {
                Service.gI().sendThongBao(player, "Sức mạnh của bạn không đủ để thực hiện");
                return false;
            }
        } else {
            Service.gI().sendThongBao(player, "Sức mạnh của bạn đã đạt tới mức tối đa");
            return false;
        }
    }

    public boolean openPowerSpeed(Player player) {
        if (player.nPoint.limitPower < getMaxPowerLimitLevel()) {
            player.nPoint.limitPower++;
            if (!player.isPet) {
                Service.gI().sendThongBao(player, "Giới hạn sức mạnh của bạn đã được tăng lên 1 bậc");
            } else {
                Service.gI().sendThongBao(((Pet) player).master, "Giới hạn sức mạnh của đệ tử đã được tăng lên 1 bậc");
            }
            return true;
        } else {
            if (!player.isPet) {
                Service.gI().sendThongBao(player, "Sức mạnh của bạn đã đạt tới mức tối đa");
            } else {
                Service.gI().sendThongBao(((Pet) player).master, "Giới hạn sức mạnh của đệ tử đã đạt tới mức tối đa");
            }
            return false;
        }
    }
}
