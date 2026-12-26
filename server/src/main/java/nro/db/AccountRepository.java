package nro.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Truy vấn & cập nhật trạng thái tài khoản trên `commonPool` (`nrobakhi_common.account`).
 * 0 SELECT * — liệt kê cột tường minh.
 */
public final class AccountRepository {

    public enum AuthStatus {
        OK,
        INVALID_CREDENTIALS,
        BANNED,
        NOT_ACTIVE
    }

    public record AuthResult(AuthStatus status, AccountRecord account) {
        public boolean isOk() {
            return status == AuthStatus.OK && account != null;
        }
    }

    private static final String SQL_FIND_BY_USERNAME = """
            SELECT id, username, password, ban, is_admin, active, hong_ngoc, server_login, vnd
            FROM account
            WHERE username = ?
            LIMIT 1
            """;

    private static final String SQL_MARK_LOGGED_IN = """
            UPDATE account
            SET server_login = ?, last_time_login = NOW(), ip_address = ?
            WHERE id = ?
            """;

    private static final String SQL_MARK_LOGGED_OUT = """
            UPDATE account
            SET server_login = -1, last_time_logout = NOW()
            WHERE id = ?
            """;

    private final DatabaseManager db;

    public AccountRepository(DatabaseManager db) {
        this.db = Objects.requireNonNull(db, "DatabaseManager must not be null");
    }

    public Optional<AccountRecord> findByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = db.getCommonConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_USERNAME)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new AccountRecord(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getBoolean("ban"),
                        rs.getInt("is_admin"),
                        rs.getInt("active"),
                        rs.getInt("hong_ngoc"),
                        rs.getInt("server_login"),
                        rs.getInt("vnd")
                ));
            }
        }
    }

    public AuthResult authenticate(String username, String rawPassword, boolean requireActive) throws SQLException {
        Optional<AccountRecord> opt = findByUsername(username);
        if (opt.isEmpty()) {
            return new AuthResult(AuthStatus.INVALID_CREDENTIALS, null);
        }
        AccountRecord account = opt.get();
        if (!PasswordVerifier.verify(rawPassword, account.password())) {
            return new AuthResult(AuthStatus.INVALID_CREDENTIALS, null);
        }
        if (account.banned()) {
            return new AuthResult(AuthStatus.BANNED, account);
        }
        if (requireActive && !account.isActivated()) {
            return new AuthResult(AuthStatus.NOT_ACTIVE, account);
        }
        return new AuthResult(AuthStatus.OK, account);
    }

    public void markLoggedIn(int accountId, int serverId, String ipAddress) throws SQLException {
        try (Connection conn = db.getCommonConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_MARK_LOGGED_IN)) {
            ps.setInt(1, serverId);
            ps.setString(2, ipAddress != null ? ipAddress : "");
            ps.setInt(3, accountId);
            ps.executeUpdate();
        }
    }

    public void markLoggedOut(int accountId) throws SQLException {
        try (Connection conn = db.getCommonConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_MARK_LOGGED_OUT)) {
            ps.setInt(1, accountId);
            ps.executeUpdate();
        }
    }
}
