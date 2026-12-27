package nro.db.repository.server;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import nro.db.codec.JsonCodec;
import nro.domain.clan.Clan;

/**
 * Repository for {@code nrobakhi_sv1.clan}.
 */
public final class ClanRepository {

    private static final String SELECT_ALL_CLANS =
            "SELECT id, NAME, NAME_2, slogan, img_id, power_point, LEVEL, max_member, "
            + "capsule_clan, create_time, members, dungeon_data FROM clan";

    private static final String SELECT_MAX_CLAN_ID =
            "SELECT id FROM clan ORDER BY id DESC LIMIT 1";

    private ClanRepository() {
    }

    public static List<Clan> loadAll(Connection serverCon) throws SQLException {
        List<Clan> clans = new ArrayList<>();
        try (PreparedStatement ps = serverCon.prepareStatement(SELECT_ALL_CLANS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Clan clan = new Clan();
                clan.id = rs.getInt("id");
                clan.name = rs.getString("NAME");
                clan.name2 = rs.getString("NAME_2");
                clan.slogan = rs.getString("slogan");
                clan.imgId = rs.getByte("img_id");
                clan.powerPoint = rs.getLong("power_point");
                clan.maxMember = rs.getByte("max_member");
                clan.capsuleClan = rs.getInt("capsule_clan");
                clan.level = rs.getByte("LEVEL");
                if (clan.level < 1) {
                    clan.level = 1;
                }
                clan.createTime = (int) (rs.getTimestamp("create_time").getTime() / 1000);
                JsonCodec.decodeClanMembers(clan, rs.getString("members"));
                JsonCodec.decodeClanDungeonData(clan, rs.getString("dungeon_data"));
                clans.add(clan);
            }
        }
        try (PreparedStatement ps = serverCon.prepareStatement(SELECT_MAX_CLAN_ID);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                Clan.NEXT_ID = rs.getInt("id") + 1;
            }
        }
        return clans;
    }
}
