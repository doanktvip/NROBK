package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Đọc cấu hình chung từ bảng {@code nrobakhi_common.settings} (dùng chung giữa WebBaKhi và Game Server).
 */
public final class SettingsRepository {

    public static final int DEFAULT_MEMBERSHIP_ACTIVATION_COST = 10_000;
    public static final int DEFAULT_MEMBERSHIP_FREE_TASK_ID = 24;

    private static final String SELECT_GAME_SETTINGS =
            "SELECT membership_activation_cost, membership_free_task_id FROM settings ORDER BY id ASC LIMIT 1";

    private SettingsRepository() {
    }

    public record GameSettings(int membershipActivationCost, int membershipFreeTaskId) {
    }

    public static GameSettings load(Connection commonCon) throws SQLException {
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_GAME_SETTINGS);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return new GameSettings(DEFAULT_MEMBERSHIP_ACTIVATION_COST, DEFAULT_MEMBERSHIP_FREE_TASK_ID);
            }
            int cost = Math.max(0, rs.getInt("membership_activation_cost"));
            int freeTaskId = Math.max(0, rs.getInt("membership_free_task_id"));
            return new GameSettings(cost, freeTaskId);
        }
    }
}
