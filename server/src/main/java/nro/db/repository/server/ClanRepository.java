package nro.db.repository.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import nro.db.codec.JsonCodec;
import nro.db.pool.ServerDataSource;
import nro.domain.clan.Clan;
import nro.domain.clan.ClanMember;
import nro.utils.Logger;

/**
 * Repository for {@code nrobakhi_sv1.clan}.
 */
public final class ClanRepository {

    private static final String SELECT_ALL_CLANS =
            "SELECT id, NAME, NAME_2, slogan, img_id, power_point, LEVEL, max_member, "
            + "capsule_clan, create_time, thongTinLeader, members, dungeon_data, data_charm FROM clan";

    private static final String SELECT_MAX_CLAN_ID =
            "SELECT id FROM clan ORDER BY id DESC LIMIT 1";

    private static final String INSERT_CLAN =
            "INSERT INTO clan (id, NAME, NAME_2, slogan, img_id, power_point, LEVEL, max_member, "
            + "capsule_clan, thongTinLeader, members, dungeon_data, data_charm) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_CLAN =
            "UPDATE clan SET slogan = ?, img_id = ?, power_point = ?, max_member = ?, capsule_clan = ?, "
            + "LEVEL = ?, members = ?, NAME_2 = ?, thongTinLeader = ?, dungeon_data = ?, data_charm = ? WHERE id = ? LIMIT 1";

    private static final String UPDATE_CLAN_CLOSE =
            "UPDATE clan SET slogan = ?, img_id = ?, power_point = ?, max_member = ?, capsule_clan = ?, "
            + "LEVEL = ?, members = ?, NAME_2 = ?, thongTinLeader = ?, dungeon_data = ?, data_charm = ? WHERE id = ? LIMIT 1";

    private static final String UPDATE_DUNGEON_DATA =
            "UPDATE clan SET dungeon_data = ? WHERE id = ? LIMIT 1";

    private static final String UPDATE_CHARM_DATA =
            "UPDATE clan SET data_charm = ? WHERE id = ? LIMIT 1";

    private static final String UPDATE_LEADER_INFO =
            "UPDATE clan SET thongTinLeader = ? WHERE id = ? LIMIT 1";

    private static final String DELETE_CLAN =
            "DELETE FROM clan WHERE id = ?";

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
                JsonCodec.decodeClanLeaderInfo(clan, rs.getString("thongTinLeader"));
                JsonCodec.decodeClanMembers(clan, rs.getString("members"));
                JsonCodec.decodeClanDungeonData(clan, rs.getString("dungeon_data"));
                clan.clanCharms.loadFromJson(rs.getString("data_charm"));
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

    public static void insert(Clan clan) {
        try (Connection con = ServerDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(INSERT_CLAN)) {
            ps.setInt(1, clan.id);
            ps.setString(2, clan.name);
            ps.setString(3, clan.name2);
            ps.setString(4, clan.slogan);
            ps.setInt(5, clan.imgId);
            ps.setLong(6, clan.powerPoint);
            ps.setInt(7, clan.level);
            ps.setByte(8, clan.maxMember);
            ps.setInt(9, clan.capsuleClan);
            ps.setString(10, encodeLeaderInfo(clan));
            ps.setString(11, encodeMembers(clan));
            ps.setString(12, encodeDungeonData(clan));
            ps.setString(13, clan.clanCharms.toJson());
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(ClanRepository.class, e, "Có lỗi khi insert clan vào db");
        }
    }

    public static void update(Clan clan) {
        try (Connection con = ServerDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_CLAN)) {
            ps.setString(1, clan.slogan);
            ps.setInt(2, clan.imgId);
            ps.setLong(3, clan.powerPoint);
            ps.setByte(4, clan.maxMember);
            ps.setInt(5, clan.capsuleClan);
            ps.setInt(6, clan.level);
            ps.setString(7, encodeMembers(clan));
            ps.setString(8, clan.name2);
            ps.setString(9, encodeLeaderInfo(clan));
            ps.setString(10, encodeDungeonData(clan));
            ps.setString(11, clan.clanCharms.toJson());
            ps.setInt(12, clan.id);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(ClanRepository.class, e, "Có lỗi khi update clan vào db");
        }
    }

    public static void saveAll(List<Clan> clans) {
        try (Connection con = ServerDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_CLAN_CLOSE)) {
            for (Clan clan : clans) {
                ps.setString(1, clan.slogan);
                ps.setInt(2, clan.imgId);
                ps.setLong(3, clan.powerPoint);
                ps.setByte(4, clan.maxMember);
                ps.setInt(5, clan.capsuleClan);
                ps.setInt(6, clan.level);
                ps.setString(7, encodeMembers(clan));
                ps.setString(8, clan.name2);
                ps.setString(9, encodeLeaderInfo(clan));
                ps.setString(10, encodeDungeonData(clan));
                ps.setString(11, clan.clanCharms.toJson());
                ps.setInt(12, clan.id);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (Exception e) {
            Logger.logException(ClanRepository.class, e, "Lỗi save clan khi đóng server");
        }
    }

    public static void updateDungeonData(int clanId, Clan clan) {
        try (Connection con = ServerDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_DUNGEON_DATA)) {
            ps.setString(1, encodeDungeonData(clan));
            ps.setInt(2, clanId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(ClanRepository.class, e, "Có lỗi khi update dungeon_data clan");
        }
    }

    public static void updateCharmData(Clan clan) {
        if (clan == null) {
            return;
        }
        try (Connection con = ServerDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_CHARM_DATA)) {
            ps.setString(1, clan.clanCharms.toJson());
            ps.setInt(2, clan.id);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(ClanRepository.class, e, "Có lỗi khi update data_charm clan");
        }
    }

    public static void updateLeaderInfo(int clanId, Clan clan) {
        try (Connection con = ServerDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_LEADER_INFO)) {
            ps.setString(1, encodeLeaderInfo(clan));
            ps.setInt(2, clanId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(ClanRepository.class, e, "Có lỗi khi update thongTinLeader clan");
        }
    }

    public static void delete(int clanId) {
        try (Connection con = ServerDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(DELETE_CLAN)) {
            ps.setInt(1, clanId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(ClanRepository.class, e, "Có lỗi khi xóa clan khỏi db");
        }
    }

    public static String encodeMembers(Clan clan) {
        JsonArray members = new JsonArray();
        for (ClanMember cm : clan.getMembers()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("id", cm.id);
            obj.addProperty("name", cm.name);
            obj.addProperty("head", cm.head);
            obj.addProperty("body", cm.body);
            obj.addProperty("leg", cm.leg);
            obj.addProperty("role", cm.role);
            obj.addProperty("donate", cm.donate);
            obj.addProperty("receive_donate", cm.receiveDonate);
            obj.addProperty("member_point", cm.memberPoint);
            obj.addProperty("clan_point", cm.clanPoint);
            obj.addProperty("join_time", cm.joinTime);
            obj.addProperty("ask_pea_time", cm.timeAskPea);
            obj.addProperty("power", cm.powerPoint);
            members.add(obj);
        }
        return members.toString();
    }

    public static String encodeDungeonData(Clan clan) {
        JsonObject root = new JsonObject();
        JsonObject doanhtrai = new JsonObject();
        doanhtrai.addProperty("last_time_open", clan.lastTimeOpenDoanhTrai);
        JsonObject bdkb = new JsonObject();
        bdkb.addProperty("times_today", 0);
        bdkb.addProperty("level_done", clan.levelDoneBanDoKhoBau);
        bdkb.addProperty("time_done", clan.thoiGianHoanThanhBDKB);
        JsonObject khigas = new JsonObject();
        khigas.addProperty("times_today", 0);
        khigas.addProperty("level_done", clan.levelDoneKhiGas);
        khigas.addProperty("time_done", clan.thoiGianHoanThanhKhiGas);
        JsonObject cdrd = new JsonObject();
        cdrd.addProperty("times_today", 0);
        cdrd.addProperty("level_done", clan.levelDoneCDRD);
        cdrd.addProperty("time_done", clan.thoiGianHoanThanhCDRD);
        root.add("doanhtrai", doanhtrai);
        root.add("bdkb", bdkb);
        root.add("khigas", khigas);
        root.add("cdrd", cdrd);
        return root.toString();
    }

    public static String encodeLeaderInfo(Clan clan) {
        ClanMember leader = clan.getLeader();
        if (leader == null) {
            return "[0,\"\",102,103,104]";
        }
        JsonArray arr = new JsonArray();
        arr.add(leader.id);
        arr.add(leader.name != null ? leader.name : "");
        arr.add(leader.head);
        arr.add(leader.body);
        arr.add(leader.leg);
        return arr.toString();
    }
}
