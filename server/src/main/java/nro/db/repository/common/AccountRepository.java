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

    private static final String SELECT_ACCOUNT_STATUS_BY_ID =
            "SELECT active, vnd, hong_ngoc FROM account WHERE id = ? LIMIT 1";

    private static final String SELECT_HONG_NGOC_BY_ID =
            "SELECT hong_ngoc FROM account WHERE id = ? LIMIT 1";

    private static final String UPDATE_WITHDRAW_HONG_NGOC_ATOMIC =
            "UPDATE account SET hong_ngoc = hong_ngoc - ? WHERE id = ? AND hong_ngoc >= ?";

    private static final String UPDATE_ACTIVATE_PAID_MEMBERSHIP_ATOMIC =
            "UPDATE account SET vnd = vnd - ?, active = 1 WHERE id = ? AND active = 0 AND vnd >= ?";

    private static final String UPDATE_ACTIVATE_FREE_MEMBERSHIP_ATOMIC =
            "UPDATE account SET active = 1 WHERE id = ? AND active = 0";

    private AccountRepository() {
    }

    public record AccountStatus(boolean active, int vnd, int hongNgoc) {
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

    public static AccountStatus findAccountStatusById(int accountId) {
        if (accountId <= 0) {
            return null;
        }
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ACCOUNT_STATUS_BY_ID)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new AccountStatus(
                        rs.getBoolean("active"),
                        rs.getInt("vnd"),
                        rs.getInt("hong_ngoc"));
            }
        } catch (Exception e) {
            Logger.logException(AccountRepository.class, e, "Error loading account status id=" + accountId);
            return null;
        }
    }

    public static int getHongNgocById(int accountId) {
        if (accountId <= 0) {
            return 0;
        }
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_HONG_NGOC_BY_ID)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Math.max(0, rs.getInt("hong_ngoc")) : 0;
            }
        } catch (Exception e) {
            Logger.logException(AccountRepository.class, e, "Error loading hong_ngoc id=" + accountId);
            return 0;
        }
    }

    public static boolean withdrawHongNgocAtomic(int accountId, int amount) {
        if (accountId <= 0 || amount <= 0) {
            return false;
        }
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_WITHDRAW_HONG_NGOC_ATOMIC)) {
            ps.setInt(1, amount);
            ps.setInt(2, accountId);
            ps.setInt(3, amount);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.logException(AccountRepository.class, e, "Error withdrawing hong_ngoc id=" + accountId);
            return false;
        }
    }

    public static boolean activatePaidMembershipAtomic(int accountId, int cost) {
        if (accountId <= 0 || cost <= 0) {
            return false;
        }
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_ACTIVATE_PAID_MEMBERSHIP_ATOMIC)) {
            ps.setInt(1, cost);
            ps.setInt(2, accountId);
            ps.setInt(3, cost);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.logException(AccountRepository.class, e, "Error activating paid membership id=" + accountId);
            return false;
        }
    }

    public static boolean activateFreeMembershipAtomic(int accountId) {
        if (accountId <= 0) {
            return false;
        }
        try (Connection con = CommonDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_ACTIVATE_FREE_MEMBERSHIP_ATOMIC)) {
            ps.setInt(1, accountId);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.logException(AccountRepository.class, e, "Error activating free membership id=" + accountId);
            return false;
        }
    }
}
