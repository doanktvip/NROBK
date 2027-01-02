package nro.domain.item;

import java.io.IOException;
import java.util.Map;
import nro.consts.ConstItem;
import nro.consts.ConstOption;
import nro.consts.ConstPlayer;
import nro.domain.common.Service;
import nro.domain.dungeon.BanDoKhoBau;
import nro.domain.dungeon.DestronGas;
import nro.domain.dungeon.RedRibbonHQ;
import nro.domain.dungeon.SnakeWay;
import nro.domain.player.Fusion;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import nro.network.Message;
import nro.utils.Logger;
import static nro.domain.item.ItemTime.*;

/**
 * Sends timed buff icons ({@code -106}), dungeon/event text timers ({@code 65}),
 * and auto-play flag ({@code -116}) to the Unity client.
 */
public class ItemTimeService {

    private static final int ICON_OPEN_POWER = 3783;
    private static final int ICON_TDLT = 4387;
    private static final int ICON_KILIS = 15359;
    private static final int ICON_GTPT = 3778;

    private static ItemTimeService i;

    public static ItemTimeService gI() {
        if (i == null) {
            i = new ItemTimeService();
        }
        return i;
    }

    public void sendAllItemTime(Player player) {
        if (player == null || player.itemTime == null) {
            return;
        }
        sendTextBanDoKhoBau(player);
        sendTextDoanhTrai(player);
        sendTextConDuongRanDoc(player);
        sendTextKhiGasHuyDiet(player);
        sendTextTimePickDoanhTrai(player);

        long now = System.currentTimeMillis();
        if (player.fusion != null && player.fusion.typeFusion == ConstPlayer.LUONG_LONG_NHAT_THE) {
            int fusionSec = (int) ((Fusion.TIME_FUSION - (now - player.fusion.lastTimeFusion)) / 1000L);
            if (fusionSec > 0) {
                sendItemTime(player, player.gender == ConstPlayer.NAMEC ? 3901 : 3790, fusionSec);
            }
        }

        // Branch "buffs": dynamic icon from item_template.icon_id
        for (Map.Entry<Integer, Long> entry : player.itemTime.getActiveBuffsSnapshot().entrySet()) {
            long remMs = entry.getValue() - now;
            if (remMs <= 0L) {
                continue;
            }
            int iconId = ItemTimeEffectService.resolveIconId(entry.getKey());
            if (iconId > 0) {
                sendItemTime(player, iconId, toClientSeconds(remMs));
            }
        }

        // Branch "sys": open_power, tdlt, kilis, gtpt, fast_change_zone
        sendSystemTimerIcon(player, SYS_OPEN_POWER, ICON_OPEN_POWER, now);
        sendSystemTimerIcon(player, SYS_TDLT, ICON_TDLT, now);
        sendSystemTimerIcon(player, SYS_KILIS, ICON_KILIS, now);
        sendSystemTimerIcon(player, SYS_GTPT, ICON_GTPT, now);
        sendSystemTimerIcon(player, SYS_FAST_CHANGE_ZONE, resolveFastChangeZoneIconId(), now);
    }

    public static int resolveFastChangeZoneIconId() {
        Template.ItemTemplate tpl = ItemService.gI().getTemplate((short) ConstItem.CHUYEN_KHU_NHANH);
        return (tpl != null && tpl.iconID > 0) ? tpl.iconID : ICON_TDLT;
    }

    private void sendSystemTimerIcon(Player player, String key, int iconId, long now) {
        long remMs = player.itemTime.getSystemTimerRemainingMs(key, now);
        if (remMs > 0L) {
            sendItemTime(player, iconId, toClientSeconds(remMs));
        }
    }

    private static int toClientSeconds(long remMs) {
        long sec = Math.max(1L, remMs / 1000L);
        return (int) Math.min(Short.MAX_VALUE, sec);
    }

    public void turnOnTDLT(Player player, Item item) {
        int min = 0;
        int minleft = 0;
        for (Item.ItemOption io : item.itemOptions) {
            if (io.optionTemplate != null && io.optionTemplate.id == 1) {
                min = io.param;
                minleft = Math.max((min * 60 - 30000) / 60, 0);
                io.param = Math.max(minleft, 0);
                break;
            }
        }

        int timeTDLTInSeconds = Math.min((min - minleft) * 60, 30000);
        player.itemTime.setSystemTimer(SYS_TDLT, timeTDLTInSeconds * 1000L);
        sendCanAutoPlay(player);
        sendItemTime(player, ICON_TDLT, timeTDLTInSeconds);
        InventoryService.gI().sendItemBags(player);
    }

    public void turnOffTDLT(Player player, Item item) {
        long remMs = player.itemTime.getSystemTimerRemainingMs(SYS_TDLT);
        player.itemTime.removeSystemTimer(SYS_TDLT);
        for (Item.ItemOption io : item.itemOptions) {
            if (io.optionTemplate != null && io.optionTemplate.id == 1) {
                io.param += (short) (remMs / 60_000L);
                break;
            }
        }
        sendCanAutoPlay(player);
        removeItemTime(player, ICON_TDLT);
        InventoryService.gI().sendItemBags(player);
    }

    public void turnOnFastChangeZone(Player player, Item item) {
        if (player == null || player.itemTime == null || item == null || item.itemOptions == null) {
            return;
        }
        Item.ItemOption durationOpt = null;
        for (Item.ItemOption io : item.itemOptions) {
            if (io != null && io.optionTemplate != null && io.optionTemplate.id == ConstOption.USE_DURATION_MINUTES) {
                durationOpt = io;
                break;
            }
        }
        if (durationOpt == null || durationOpt.param <= 0) {
            if (player.getSession() != null) {
                Service.gI().sendThongBao(player,
                        "Vật phẩm đã hết thời gian sử dụng, hãy mua thêm trong shop để cộng thêm thời gian!");
            }
            return;
        }

        int drawMinutes = Math.min(durationOpt.param, 500);
        durationOpt.param = Math.max(0, durationOpt.param - drawMinutes);
        int seconds = drawMinutes * 60;
        player.itemTime.setSystemTimer(SYS_FAST_CHANGE_ZONE, seconds * 1000L);
        if (player.getSession() != null) {
            sendItemTime(player, resolveFastChangeZoneIconId(), seconds);
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Đã bật giảm thời gian đổi khu (còn 5 giây)!");
        }
    }

    public void turnOffFastChangeZone(Player player, Item item) {
        if (player == null || player.itemTime == null || item == null) {
            return;
        }
        long remMs = player.itemTime.getSystemTimerRemainingMs(SYS_FAST_CHANGE_ZONE);
        player.itemTime.removeSystemTimer(SYS_FAST_CHANGE_ZONE);
        int refundMinutes = (int) Math.max(0L, remMs / 60_000L);

        Item.ItemOption durationOpt = null;
        if (item.itemOptions != null) {
            for (Item.ItemOption io : item.itemOptions) {
                if (io != null && io.optionTemplate != null && io.optionTemplate.id == ConstOption.USE_DURATION_MINUTES) {
                    durationOpt = io;
                    break;
                }
            }
        }
        if (durationOpt != null) {
            durationOpt.param += refundMinutes;
        } else if (item.itemOptions != null) {
            item.itemOptions.add(new Item.ItemOption(ConstOption.USE_DURATION_MINUTES, refundMinutes));
        }

        if (player.getSession() != null) {
            removeItemTime(player, resolveFastChangeZoneIconId());
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Đã tắt giảm thời gian đổi khu");
        }
    }

    public void sendCanAutoPlay(Player player) {
        Message msg = null;
        try {
            msg = new Message(-116);
            msg.writer().writeByte(player.itemTime != null && player.itemTime.hasSystemTimer(SYS_TDLT) ? 1 : 0);
            player.sendMessage(msg);
        } catch (IOException e) {
            Logger.logException(ItemTimeService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendTextDoanhTrai(Player player) {
        if (player.clan != null && !player.clan.haveGoneDoanhTrai
                && player.clan.lastTimeOpenDoanhTrai != 0) {
            int secondPassed = (int) ((System.currentTimeMillis() - player.clan.lastTimeOpenDoanhTrai) / 1000);
            int secondsLeft = (RedRibbonHQ.TIME_DOANH_TRAI / 1000) - secondPassed;
            if (secondsLeft < 0 || secondsLeft > 1800) {
                return;
            }
            sendTextTime(player, DOANH_TRAI, "Trại độc nhãn:", secondsLeft);
        }
    }

    public void sendTextTimePickDoanhTrai(Player player) {
        if (player.clan != null && player.clan.doanhTrai != null && player.clan.doanhTrai.isTimePicking) {
            int secondPassed = (int) ((System.currentTimeMillis() - player.clan.doanhTrai.lastTimePick) / 1000);
            int secondsLeft = (RedRibbonHQ.TIME_PICK_DOANH_TRAI / 1000) - secondPassed;
            if (secondsLeft < 0 || secondsLeft > 1800) {
                return;
            }
            sendTextTime(player, DOANH_TRAI, "Trại độc nhãn:", secondsLeft);
        }
    }

    public void sendTextBanDoKhoBau(Player player) {
        if (player.clan != null
                && player.clan.lastTimeOpenBanDoKhoBau != 0) {
            int secondPassed = (int) ((System.currentTimeMillis() - player.clan.lastTimeOpenBanDoKhoBau) / 1000);
            int secondsLeft = (BanDoKhoBau.TIME_BAN_DO_KHO_BAU / 1000) - secondPassed;
            if (secondsLeft < 0 || secondsLeft > 1800) {
                return;
            }
            sendTextTime(player, BAN_DO_KHO_BAU, "Hang kho báu:", secondsLeft);
        }
    }

    public void sendTextXinbato(Player player) {
        sendTextTime(player, BAN_DO_KHO_BAU, "Tìm nước cho Xinbatô ở đảo Kame hoặc đảo Guru", 30);
    }

    public void sendTextConDuongRanDoc(Player player) {
        if (player.clan != null
                && player.clan.lastTimeOpenConDuongRanDoc != 0) {
            int secondPassed = (int) ((System.currentTimeMillis() - player.clan.lastTimeOpenConDuongRanDoc) / 1000);
            int secondsLeft = (SnakeWay.TIME_CON_DUONG_RAN_DOC / 1000) - secondPassed;
            if (secondsLeft < 0 || secondsLeft > 1800) {
                return;
            }
            sendTextTime(player, CON_DUONG_RAN_DOC, "Con đường rắn độc:", secondsLeft);
        }
    }

    public void sendTextKhiGasHuyDiet(Player player) {
        if (player.clan != null
                && player.clan.lastTimeOpenKhiGasHuyDiet != 0) {
            int secondPassed = (int) ((System.currentTimeMillis() - player.clan.lastTimeOpenKhiGasHuyDiet) / 1000);
            int secondsLeft = (DestronGas.TIME_KHI_GAS_HUY_DIET / 1000) - secondPassed;
            if (secondsLeft < 0 || secondsLeft > 1800) {
                return;
            }
            sendTextTime(player, KHI_GAS_HUY_DIET, "Khí gas hủy diệt:", secondsLeft);
        }
    }

    public void sendTextTimeKeoBuaBao(Player player, int time) {
        sendTextTime(player, TIME_KEO_BUA_BAO, "Thời gian : ", time);
    }

    public void removeTextDoanhTrai(Player player) {
        removeTextTime(player, DOANH_TRAI);
    }

    public void removeTextBanDoKhoBau(Player player) {
        removeTextTime(player, BAN_DO_KHO_BAU);
    }

    public void removeTextConDuongRanDoc(Player player) {
        removeTextTime(player, CON_DUONG_RAN_DOC);
    }

    public void removeTextKhiGasHuyDiet(Player player) {
        removeTextTime(player, KHI_GAS_HUY_DIET);
    }

    public void removeTextTime(Player player, byte id) {
        sendTextTime(player, id, null, 0);
    }

    public void sendTextTime(Player player, byte id, String text, int seconds) {
        Message msg = null;
        try {
            msg = new Message(65);
            msg.writer().writeByte(id);
            msg.writer().writeUTF(text == null ? "" : text);
            msg.writer().writeShort(seconds);
            player.sendMessage(msg);
        } catch (IOException e) {
            Logger.logException(ItemTimeService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendItemTime(Player player, int iconId, int seconds) {
        Message msg = null;
        try {
            msg = new Message(-106);
            msg.writer().writeShort(iconId);
            msg.writer().writeShort(seconds);
            player.sendMessage(msg);
        } catch (IOException e) {
            Logger.logException(ItemTimeService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void removeItemTime(Player player, int iconId) {
        sendItemTime(player, iconId, 0);
    }
}
