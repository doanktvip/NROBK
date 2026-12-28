package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import nro.db.LocalManager;
import nro.db.pool.CommonDataSource;
import nro.utils.Logger;
import nro.utils.PasswordUtil;

/**
 * Repository for {@code nrobakhi_common.account}.
 */
public final class AccountRepository {

    private static final String SELECT_ACCOUNT_BY_USERNAME =
            "SELECT id, username, password, is_admin, ban, active, hong_ngoc, vnd, tongnap, last_time_login, last_time_logout "
            + "FROM account WHERE username = ? LIMIT 1";

    private static final String SELECT_PASSWORD_BY_ID =
            "SELECT password FROM account WHERE id = ? LIMIT 1";

    private static final String UPDATE_LOGOUT =
            "UPDATE account SET last_time_logout = ?, server_login = 0 WHERE id = ?";

    private static final String UPDATE_PASSWORD =
            "UPDATE account SET password = ? WHERE id = ? AND username = ?";

    private static final String UPDATE_UNBAN =
            "UPDATE account SET ban = 0 WHERE id = ? AND username = ?";

    private static final String UPDATE_SUB_VND =
            "UPDATE account SET vnd = (vnd - ?) WHERE id = ?";

    private AccountRepository() {
    }

    public record AccountSummary(
            int id,
            String username,
            boolean isAdmin,
            boolean banned,
            boolean active,
            int hongNgoc,
            int vnd,
            int tongnap
    ) {
    }

    public static AccountSummary findByUsername(String username) throws SQLException {
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ACCOUNT_BY_USERNAME)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new AccountSummary(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getBoolean("is_admin"),
                        rs.getBoolean("ban"),
                        rs.getBoolean("active"),
                        rs.getInt("hong_ngoc"),
                        rs.getInt("vnd"),
                        rs.getInt("tongnap")
                );
            }
        }
    }

    public static boolean verifyPassword(int accountId, String rawPassword) {
        if (accountId <= 0 || rawPassword == null) {
            return false;
        }
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_PASSWORD_BY_ID)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                return PasswordUtil.verifyPassword(rawPassword, rs.getString("password"));
            }
        } catch (Exception e) {
            Logger.logException(AccountRepository.class, e, "Error verifying account password");
            return false;
        }
    }

    public static void markLogout(int accountId, Timestamp logoutTime) {
        try {
            LocalManager.executeCommonUpdate(UPDATE_LOGOUT, logoutTime, accountId);
        } catch (Exception e) {
            Logger.logException(AccountRepository.class, e, "Error updating account logout");
        }
    }

    public static void updatePassword(int accountId, String username, String password) throws Exception {
        LocalManager.executeCommonUpdate(UPDATE_PASSWORD, password, accountId, username);
    }

    public static void unbanAccount(int accountId, String username) throws Exception {
        LocalManager.executeCommonUpdate(UPDATE_UNBAN, accountId, username);
    }

    public static boolean subtractVnd(int accountId, int amount) {
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_SUB_VND)) {
            ps.setInt(1, amount);
            ps.setInt(2, accountId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            Logger.logException(AccountRepository.class, e, "Error subtracting vnd");
            return false;
        }
    }
}
