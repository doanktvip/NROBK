package nro.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;
import nro.db.pool.CommonDataSource;
import nro.db.pool.DbPoolConfig;
import nro.db.pool.ServerDataSource;
import nro.utils.Logger;

public class LocalManager {

    public static boolean LOG_QUERY;
    private static LocalManager instance;

    static {
        Properties properties = DbPoolConfig.loadPropertiesFile();
        LOG_QUERY = Boolean.parseBoolean(DbPoolConfig.getProp(properties, "db.log",
                DbPoolConfig.getProp(properties, "database.log", "false")));
        Logger.log(Logger.GREEN, "Successfully loaded DB properties (common="
                + CommonDataSource.getDatabaseName() + ", server=" + ServerDataSource.getDatabaseName() + ")!\n");
    }

    public static LocalManager gI() {
        if (instance == null) {
            instance = new LocalManager();
        }
        return instance;
    }

    /**
     * Kết nối tới DB dùng chung (nrobakhi_common: template, account, giftcode...).
     */
    public static Connection getCommonConnection() throws SQLException {
        return CommonDataSource.getConnection();
    }

    /**
     * Kết nối tới DB riêng từng server (nrobakhi_sv1: player, clan, shop_ky_gui, super_rank, history_transaction...).
     */
    public static Connection getServerConnection() throws SQLException {
        return ServerDataSource.getConnection();
    }

    /**
     * Kết nối mặc định (trỏ về DB server gameplay).
     */
    public static Connection getConnection() throws SQLException {
        return getServerConnection();
    }

    public void release(Connection con) {
        if (con == null) {
            return;
        }
        try {
            if (!con.isClosed()) {
                con.close();
            }
        } catch (SQLException ex) {
            Logger.logException(LocalManager.class, ex);
        }
    }

    public static void close() {
        CommonDataSource.close();
        ServerDataSource.close();
    }

    public static LocalResultSet executeQuery(final String query) throws Exception {
        return executeServerQuery(query);
    }

    public static LocalResultSet executeQuery(final String query, final Object... objs) throws Exception {
        return executeServerQuery(query, objs);
    }

    public static int executeUpdate(final String query) throws Exception {
        return executeServerUpdate(query);
    }

    public static int executeUpdate(String query, final Object... objs) throws Exception {
        return executeServerUpdate(query, objs);
    }

    public static LocalResultSet executeCommonQuery(final String query) throws Exception {
        return executeQueryOn(getCommonConnection(), query);
    }

    public static LocalResultSet executeCommonQuery(final String query, final Object... objs) throws Exception {
        return executeQueryOn(getCommonConnection(), query, objs);
    }

    public static int executeCommonUpdate(final String query) throws Exception {
        return executeUpdateOn(getCommonConnection(), query);
    }

    public static int executeCommonUpdate(String query, final Object... objs) throws Exception {
        return executeUpdateOn(getCommonConnection(), query, objs);
    }

    public static LocalResultSet executeServerQuery(final String query) throws Exception {
        return executeQueryOn(getServerConnection(), query);
    }

    public static LocalResultSet executeServerQuery(final String query, final Object... objs) throws Exception {
        return executeQueryOn(getServerConnection(), query, objs);
    }

    public static int executeServerUpdate(final String query) throws Exception {
        return executeUpdateOn(getServerConnection(), query);
    }

    public static int executeServerUpdate(String query, final Object... objs) throws Exception {
        return executeUpdateOn(getServerConnection(), query, objs);
    }

    private static LocalResultSet executeQueryOn(final Connection con, final String query) throws Exception {
        try (Connection c = con;
             PreparedStatement ps = c.prepareStatement(query, ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
             ResultSet rs = ps.executeQuery()) {
            if (LOG_QUERY) {
                Logger.log(Logger.GREEN, "Thực thi thành công câu lệnh: " + ps + "\n");
            }
            return new ResultSetImpl(rs);
        } catch (Exception ex) {
            Logger.log(Logger.RED, "Có lỗi xảy ra khi thực thi câu lệnh: " + query + "\n");
            throw ex;
        }
    }

    private static LocalResultSet executeQueryOn(final Connection con, final String query, final Object... objs) throws Exception {
        try (Connection c = con;
             PreparedStatement ps = c.prepareStatement(query, ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY)) {
            for (int i = 0; i < objs.length; ++i) {
                ps.setObject(i + 1, objs[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (LOG_QUERY) {
                    Logger.log(Logger.GREEN, "Thực thi thành công câu lệnh: " + ps + "\n");
                }
                return new ResultSetImpl(rs);
            }
        } catch (Exception ex) {
            Logger.log(Logger.RED, "Có lỗi xảy ra khi thực thi câu lệnh: " + query + "\n");
            throw ex;
        }
    }

    private static int executeUpdateOn(final Connection con, final String query) throws Exception {
        try (Connection c = con; PreparedStatement ps = c.prepareStatement(query)) {
            if (LOG_QUERY) {
                Logger.log(Logger.GREEN, "Thực thi thành công câu lệnh: " + ps + "\n");
            }
            return ps.executeUpdate();
        } catch (Exception ex) {
            Logger.log(Logger.RED, "Có lỗi xảy ra khi thực thi câu lệnh: " + query + "\n");
            throw ex;
        }
    }

    private static int executeUpdateOn(final Connection con, String query, final Object... objs) throws Exception {
        if (query.indexOf("insert") == 0 && query.lastIndexOf("()") == query.length() - 2) {
            final StringBuilder sb = new StringBuilder();
            sb.append("(");
            for (int i = 0; i < objs.length; ++i) {
                sb.append("?");
                if (i < objs.length - 1) {
                    sb.append(",");
                } else {
                    sb.append(")");
                }
            }
            query = query.replace("()", sb.toString());
        }
        try (Connection c = con; PreparedStatement ps = c.prepareStatement(query)) {
            for (int j = 0; j < objs.length; ++j) {
                ps.setObject(j + 1, objs[j]);
            }
            if (LOG_QUERY) {
                Logger.log(Logger.GREEN, "Thực thi thành công câu lệnh: " + ps + "\n");
            }
            return ps.executeUpdate();
        } catch (Exception ex) {
            Logger.log(Logger.RED, "Có lỗi xảy ra khi thực thi câu lệnh: " + query + "\n");
            throw ex;
        }
    }
}
