package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.domain.player.system.Template.FlagBag;

/**
 * Repository for {@code nrobakhi_common.flag_bag} and {@code nrobakhi_common.clan_flag}.
 */
public final class ClanFlagRepository {

    private static final String SELECT_FLAG_BAGS =
            "SELECT id, icon_data FROM flag_bag ORDER BY id";

    private static final String SELECT_CLAN_FLAGS =
            "SELECT flag_bag_id, name, icon_id, cost_type, cost_icon_id, price, sort_order, is_active "
            + "FROM clan_flag WHERE is_active = 1 ORDER BY sort_order, flag_bag_id";

    private ClanFlagRepository() {
    }

    public record ClanFlagTemplate(
            int flagBagId,
            String name,
            int iconId,
            String costType,
            int costIconId,
            long price,
            int sortOrder,
            boolean active
    ) {
    }

    public static List<FlagBag> loadFlagBags(Connection commonCon) throws SQLException {
        List<FlagBag> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_FLAG_BAGS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                FlagBag flagBag = new FlagBag();
                flagBag.id = rs.getInt("id");
                flagBag.name = "";
                flagBag.gold = 0;
                flagBag.gem = 0;
                String rawIconData = rs.getString("icon_data");
                if (rawIconData != null && !rawIconData.isBlank()) {
                    String[] iconData = rawIconData.split(",");
                    flagBag.iconEffect = new short[iconData.length];
                    for (int j = 0; j < iconData.length; j++) {
                        flagBag.iconEffect[j] = Short.parseShort(iconData[j].trim());
                    }
                    flagBag.iconId = flagBag.iconEffect.length > 0 ? flagBag.iconEffect[0] : -1;
                } else {
                    flagBag.iconEffect = new short[0];
                    flagBag.iconId = -1;
                }
                list.add(flagBag);
            }
        }
        return list;
    }

    public static List<ClanFlagTemplate> loadClanFlags(Connection commonCon, List<FlagBag> flagBags) throws SQLException {
        List<ClanFlagTemplate> result = new ArrayList<>();
        Map<Integer, FlagBag> bagById = new LinkedHashMap<>();
        if (flagBags != null) {
            for (FlagBag fb : flagBags) {
                bagById.put(fb.id, fb);
            }
        }
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_CLAN_FLAGS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ClanFlagTemplate tpl = new ClanFlagTemplate(
                        rs.getInt("flag_bag_id"),
                        rs.getString("name"),
                        rs.getInt("icon_id"),
                        rs.getString("cost_type"),
                        rs.getInt("cost_icon_id"),
                        rs.getLong("price"),
                        rs.getInt("sort_order"),
                        rs.getBoolean("is_active")
                );
                result.add(tpl);
                // Enrich matching FlagBag metadata from clan_flag
                FlagBag fb = bagById.get(tpl.flagBagId());
                if (fb != null) {
                    fb.name = tpl.name();
                    if (tpl.iconId() > 0) {
                        fb.iconId = (short) tpl.iconId();
                    }
                    if ("GOLD".equalsIgnoreCase(tpl.costType())) {
                        fb.gold = (int) Math.min(tpl.price(), Integer.MAX_VALUE);
                    } else if ("GEM".equalsIgnoreCase(tpl.costType())) {
                        fb.gem = (int) Math.min(tpl.price(), Integer.MAX_VALUE);
                    }
                }
            }
        }
        return result;
    }
}
