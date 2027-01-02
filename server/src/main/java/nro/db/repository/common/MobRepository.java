package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import nro.domain.player.system.Template.MobTemplate;

/**
 * Repository for {@code nrobakhi_common.mob_template} and {@code nrobakhi_common.mob_drop_template}.
 */
public final class MobRepository {

    private static final String SELECT_MOB_TEMPLATES =
            "SELECT id, type, name, range_move, dart_type, speed FROM mob_template ORDER BY id";

    private static final String SELECT_MOB_DROPS =
            "SELECT id, map_id, mob_id, group_code, item_id, quantity_min, quantity_max, "
            + "rate_pct, options_json, owner_only, note, is_active, event_code "
            + "FROM mob_drop_template WHERE is_active = 1 ORDER BY id";

    private MobRepository() {
    }

    public record MobDropTemplate(
            int id,
            Integer mapId,
            Integer mobId,
            String groupCode,
            int itemId,
            int quantityMin,
            int quantityMax,
            double ratePct,
            String optionsJson,
            boolean ownerOnly,
            String note,
            boolean active,
            String eventCode
    ) {
        public MobDropTemplate(
                int id,
                Integer mapId,
                Integer mobId,
                String groupCode,
                int itemId,
                int quantityMin,
                int quantityMax,
                double ratePct,
                String optionsJson,
                boolean ownerOnly,
                String note,
                boolean active
        ) {
            this(id, mapId, mobId, groupCode, itemId, quantityMin, quantityMax,
                    ratePct, optionsJson, ownerOnly, note, active, null);
        }
    }

    public static List<MobTemplate> loadMobTemplates(Connection commonCon) throws SQLException {
        List<MobTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_MOB_TEMPLATES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MobTemplate mobTemp = new MobTemplate();
                mobTemp.id = rs.getByte("id");
                mobTemp.type = rs.getByte("type");
                mobTemp.name = rs.getString("name");
                mobTemp.hp = 100;
                mobTemp.rangeMove = rs.getByte("range_move");
                mobTemp.speed = rs.getByte("speed");
                mobTemp.dartType = rs.getByte("dart_type");
                mobTemp.percentDame = 5;
                mobTemp.percentTiemNang = 50;
                list.add(mobTemp);
            }
        }
        return list;
    }

    /**
     * Group C: Load {@code mob_drop_template}.
     */
    public static List<MobDropTemplate> loadMobDropTemplates(Connection commonCon) throws SQLException {
        List<MobDropTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_MOB_DROPS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int rawMapId = rs.getInt("map_id");
                Integer mapId = rs.wasNull() ? null : rawMapId;
                int rawMobId = rs.getInt("mob_id");
                Integer mobId = rs.wasNull() ? null : rawMobId;
                list.add(new MobDropTemplate(
                        rs.getInt("id"),
                        mapId,
                        mobId,
                        rs.getString("group_code"),
                        rs.getInt("item_id"),
                        rs.getInt("quantity_min"),
                        rs.getInt("quantity_max"),
                        rs.getDouble("rate_pct"),
                        rs.getString("options_json"),
                        rs.getBoolean("owner_only"),
                        rs.getString("note"),
                        rs.getBoolean("is_active"),
                        rs.getString("event_code")
                ));
            }
        }
        return list;
    }
}
