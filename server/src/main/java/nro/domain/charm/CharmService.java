package nro.domain.charm;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import nro.db.repository.server.ClanRepository;
import nro.domain.common.Service;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.player.system.Template.ItemTemplate;

/**
 * Điều phối kích hoạt, kiểm tra hiệu lực và tính thời hạn còn lại cho cả Bùa cá nhân &amp; Bùa bang hội.
 */
public final class CharmService {

    private static final CharmService INSTANCE = new CharmService();

    private CharmService() {
    }

    public static CharmService gI() {
        return INSTANCE;
    }

    /**
     * Kích hoạt hoặc gia hạn bùa theo {@code itemId} trong {@code minutes} phút.
     * <ul>
     *   <li>{@link CharmScope#PERSONAL}: cộng thời hạn vào {@code player.charms}.</li>
     *   <li>{@link CharmScope#CLAN}: cộng thời hạn vào {@code player.clan.clanCharms},
     *       lưu ngay xuống DB qua {@link ClanRepository#updateCharmData(nro.domain.clan.Clan)},
     *       tính lại &amp; đồng bộ chỉ số cho toàn bộ thành viên bang đang online kèm thông báo.</li>
     * </ul>
     */
    public boolean activateCharm(Player player, int itemId, long minutes) {
        if (player == null || minutes <= 0L) {
            return false;
        }
        Optional<CharmType> optType = CharmType.fromItemId(itemId);
        if (optType.isEmpty()) {
            return false;
        }
        CharmType type = optType.get();
        if (type.scope == CharmScope.PERSONAL) {
            if (player.charms == null) {
                return false;
            }
            boolean ok = player.charms.addMinutes(type, minutes);
            if (ok && player.nPoint != null) {
                player.nPoint.calPoint();
                Service.gI().point(player);
            }
            return ok;
        }

        // Bùa bang hội (CLAN)
        if (player.clan == null) {
            Service.gI().sendThongBao(player, "Bạn cần gia nhập bang hội mới có thể sử dụng bùa bang hội!");
            return false;
        }
        if (!player.clan.clanCharms.addMinutes(type, minutes)) {
            return false;
        }
        ClanRepository.updateCharmData(player.clan);

        String charmName = resolveCharmName(type);
        String durationText = formatDuration(minutes);
        String notice = player.name + " đã kích hoạt " + charmName + " (" + durationText + ") cho toàn bang!";

        List<Player> onlineMembers = new ArrayList<>(player.clan.membersInGame);
        for (int i = onlineMembers.size() - 1; i >= 0; i--) {
            Player member = onlineMembers.get(i);
            if (member == null || member.nPoint == null) {
                continue;
            }
            member.nPoint.calPoint();
            Service.gI().point(member);
            Service.gI().sendThongBao(member, notice);
        }
        return true;
    }

    public boolean hasPersonalCharm(Player player, CharmType type) {
        return player != null
                && player.charms != null
                && type != null
                && type.scope == CharmScope.PERSONAL
                && player.charms.isActive(type);
    }

    /**
     * Kiểm tra sư phụ có đang bật Bùa Đệ Tử ({@code 522}) hoặc Bùa Đệ Tử x2 ({@code 671}) hay không.
     */
    public boolean hasPetCharm(Player master) {
        return hasPersonalCharm(master, CharmType.DE_TU)
                || hasPersonalCharm(master, CharmType.DE_TU_X2);
    }

    public boolean hasClanCharm(Player player, CharmType type) {
        return player != null
                && player.clan != null
                && player.clan.clanCharms != null
                && type != null
                && type.scope == CharmScope.CLAN
                && player.clan.clanCharms.isActive(type);
    }

    public long getRemainingMinutes(Player player, int itemId) {
        if (player == null) {
            return 0L;
        }
        Optional<CharmType> optType = CharmType.fromItemId(itemId);
        if (optType.isEmpty()) {
            return 0L;
        }
        CharmType type = optType.get();
        if (type.scope == CharmScope.PERSONAL) {
            return player.charms != null ? player.charms.getRemainingMinutes(type) : 0L;
        }
        return (player.clan != null && player.clan.clanCharms != null)
                ? player.clan.clanCharms.getRemainingMinutes(type)
                : 0L;
    }

    public long resolveShopCharmMinutes(String shopTagName) {
        if (shopTagName == null) {
            return 60L;
        }
        return switch (shopTagName) {
            case "BUA_8H", "SHOP_BUA_BANG_8H" -> 60L * 8L;
            case "BUA_1M", "SHOP_BUA_BANG_1M" -> 60L * 24L * 30L;
            default -> 60L;
        };
    }

    private static String resolveCharmName(CharmType type) {
        ItemTemplate tpl = ItemService.gI().getTemplate((short) type.itemId);
        if (tpl != null && tpl.name != null && !tpl.name.isBlank()) {
            return tpl.name;
        }
        return type.displayName;
    }

    private static String formatDuration(long minutes) {
        if (minutes >= 1440L && minutes % 1440L == 0L) {
            return (minutes / 1440L) + " ngày";
        }
        if (minutes >= 60L && minutes % 60L == 0L) {
            return (minutes / 60L) + " giờ";
        }
        return minutes + " phút";
    }
}
