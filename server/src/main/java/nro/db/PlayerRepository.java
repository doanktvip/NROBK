package nro.db;

import nro.domain.player.BodyEquipment;
import nro.domain.player.Player;
import nro.domain.player.PlayerCurrency;
import nro.domain.player.PlayerLocation;
import nro.domain.player.PlayerStats;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.Optional;

/**
 * Đọc / tạo mới / lưu nhân vật trên `serverPool` (`nrobakhi_sv1.player`).
 * 0 SELECT * — chỉ cập nhật đúng các cột JSON thuộc phạm vi Công đoạn 2 để bảo toàn nguyên vẹn cột khác.
 */
public final class PlayerRepository {

    private static final String SQL_FIND_BY_ACCOUNT = """
            SELECT id, account_id, name, head, gender, clan_id, task_id, sub_task, task_time,
                   data_location, data_point, data_inventory, items_body
            FROM player
            WHERE account_id = ?
            LIMIT 1
            """;

    private static final String SQL_EXISTS_BY_NAME = """
            SELECT 1
            FROM player
            WHERE name = ?
            LIMIT 1
            """;

    private static final String SQL_INSERT_PLAYER = """
            INSERT INTO player (
                account_id, name, head, gender, clan_id, total_power, power_updated_at,
                task_id, sub_task, task_time,
                data_location, data_point, data_inventory, items_body,
                items_bag, items_box, items_box_caitrang, items_box_lucky_round, items_daban,
                skills, skills_shortcut, data_intrinsic, data_charm, data_item_time,
                pet, data_magic_tree, data_mabu_egg, data_duahau_egg, data_black_ball,
                data_side_task, data_clan_task, data_achievement, data_card, data_luyentap,
                vodaisinhtu, ruonggo, friends, enemies, baovetaikhoan, giftcode,
                have_tennis_space_ship
            ) VALUES (
                ?, ?, ?, ?, -1, ?, ?,
                0, 0, ?,
                ?, ?, ?, ?,
                '[]', '[]', '[]', '[]', '[]',
                '[]', '[-1,-1,-1,-1,-1]', '[0,0,0,0]', '[]', '[]',
                '[]', '[1,5,0,0,0]', '[]', '[]', '[0,0,0,0,0,0,0]',
                '[]', '[]', '[]', '[]', '[]',
                '[]', '[]', '[]', '[]', '[]', '[]',
                0
            )
            """;

    private static final String SQL_SAVE_PLAYER = """
            UPDATE player
            SET head = ?,
                total_power = ?,
                power_updated_at = ?,
                task_id = ?,
                sub_task = ?,
                task_time = ?,
                data_location = ?,
                data_point = ?,
                data_inventory = ?,
                items_body = ?
            WHERE id = ?
            """;

    private final DatabaseManager db;

    public PlayerRepository(DatabaseManager db) {
        this.db = Objects.requireNonNull(db, "DatabaseManager must not be null");
    }

    public Optional<Player> findByAccountId(int accountId) throws SQLException {
        try (Connection conn = db.getServerConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ACCOUNT)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                int gender = rs.getInt("gender");
                int fallbackMap = Player.defaultStartMapForGender(gender);
                PlayerLocation location = PlayerJsonCodec.parseLocation(rs.getString("data_location"), fallbackMap);
                PlayerStats stats = PlayerJsonCodec.parsePoint(rs.getString("data_point"), gender);
                PlayerCurrency currency = PlayerJsonCodec.parseInventory(rs.getString("data_inventory"));
                BodyEquipment body = PlayerJsonCodec.parseItemsBody(rs.getString("items_body"));

                Player loaded = new Player(
                        rs.getInt("id"),
                        rs.getInt("account_id"),
                        rs.getString("name"),
                        rs.getInt("head"),
                        gender,
                        rs.getInt("clan_id"),
                        rs.getInt("task_id"),
                        rs.getInt("sub_task"),
                        location,
                        stats,
                        currency,
                        body
                );
                loaded.setTaskTime(rs.getLong("task_time"));
                return Optional.of(loaded);
            }
        }
    }

    public boolean existsByName(String name) throws SQLException {
        if (name == null || name.isBlank()) {
            return false;
        }
        try (Connection conn = db.getServerConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_EXISTS_BY_NAME)) {
            ps.setString(1, name.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Player createPlayer(int accountId, String name, int gender, int head) throws SQLException {
        int startMap = Player.defaultStartMapForGender(gender);
        PlayerLocation location = new PlayerLocation(startMap, 100, 384);
        PlayerStats stats = PlayerStats.defaultForGender(gender);
        PlayerCurrency currency = PlayerCurrency.defaultNew();
        BodyEquipment body = new BodyEquipment();
        long now = System.currentTimeMillis();

        try (Connection conn = db.getServerConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT_PLAYER, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, accountId);
            ps.setString(2, name);
            ps.setInt(3, head);
            ps.setInt(4, gender);
            ps.setLong(5, stats.power());
            ps.setLong(6, now);
            ps.setLong(7, now);
            ps.setString(8, PlayerJsonCodec.serializeLocation(location));
            ps.setString(9, PlayerJsonCodec.serializePoint(stats));
            ps.setString(10, PlayerJsonCodec.serializeInventory(currency));
            ps.setString(11, PlayerJsonCodec.serializeItemsBody(body));
            ps.executeUpdate();

            int generatedId;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to obtain generated player id for account=" + accountId);
                }
                generatedId = keys.getInt(1);
            }
            return new Player(generatedId, accountId, name, head, gender, -1, 0, 0, location, stats, currency, body);
        }
    }

    public void savePlayer(Player player) throws SQLException {
        if (player == null) {
            return;
        }
        try (Connection conn = db.getServerConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SAVE_PLAYER)) {
            ps.setInt(1, player.head());
            ps.setLong(2, player.stats().power());
            ps.setLong(3, System.currentTimeMillis());
            ps.setInt(4, player.taskId());
            ps.setInt(5, player.subTask());
            ps.setLong(6, player.taskTime());
            ps.setString(7, PlayerJsonCodec.serializeLocation(player.location()));
            ps.setString(8, PlayerJsonCodec.serializePoint(player.stats()));
            ps.setString(9, PlayerJsonCodec.serializeInventory(player.currency()));
            ps.setString(10, PlayerJsonCodec.serializeItemsBody(player.body()));
            ps.setInt(11, player.id());
            ps.executeUpdate();
        }
    }
}
