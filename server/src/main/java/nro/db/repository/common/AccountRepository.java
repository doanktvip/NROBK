package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import nro.db.pool.CommonDataSource;

/**
 * Repository for {@code nrobakhi_common.account}.
 */
public final class AccountRepository {

    private static final String SELECT_ACCOUNT_BY_USERNAME =
            "SELECT id, username, password, is_admin, ban, active, cash, vnd, danap, last_time_login, last_time_logout "
            + "FROM account WHERE username = ? LIMIT 1";

    private AccountRepository() {
    }

    public record AccountSummary(
            int id,
            String username,
            boolean isAdmin,
            boolean banned,
            boolean active,
            int cash,
            int vnd,
            int danap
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
                        rs.getInt("cash"),
                        rs.getInt("vnd"),
                        rs.getInt("danap")
                );
            }
        }
    }
}
