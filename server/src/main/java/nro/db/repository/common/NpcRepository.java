package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import nro.domain.player.system.Template.NpcTemplate;

/**
 * Repository for {@code nrobakhi_common.npc_template}.
 */
public final class NpcRepository {

    private static final String SELECT_NPC_TEMPLATES =
            "SELECT id, name, head, body, leg, layer_mode, avatar, icon_ids_json, render_type, spawn_scope, event_code "
            + "FROM npc_template ORDER BY id";

    private NpcRepository() {
    }

    public static List<NpcTemplate> loadNpcTemplates(Connection commonCon) throws SQLException {
        List<NpcTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_NPC_TEMPLATES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                NpcTemplate npcTemp = new NpcTemplate();
                npcTemp.id = rs.getByte("id");
                npcTemp.name = rs.getString("name");
                npcTemp.head = rs.getShort("head");
                npcTemp.body = rs.getShort("body");
                npcTemp.leg = rs.getShort("leg");
                npcTemp.layerMode = rs.getByte("layer_mode");
                npcTemp.avatar = rs.getInt("avatar");
                npcTemp.iconIdsJson = rs.getString("icon_ids_json");
                String renderType = rs.getString("render_type");
                npcTemp.renderType = renderType != null ? renderType : "character";
                String spawnScope = rs.getString("spawn_scope");
                npcTemp.spawnScope = spawnScope != null ? spawnScope : "global";
                npcTemp.eventCode = rs.getString("event_code");
                list.add(npcTemp);
            }
        }
        return list;
    }
}
