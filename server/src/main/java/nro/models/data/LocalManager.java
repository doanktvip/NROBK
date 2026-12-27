package nro.models.data;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;
import nro.models.utils.Logger;

public class LocalManager {

    private static final String CONFIG_FILE = "Config.properties";
    private static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";

    private static DbPoolConfig commonConfig;
    private static DbPoolConfig serverConfig;
    public static boolean LOG_QUERY;

    private static HikariDataSource commonDataSource;
    private static HikariDataSource serverDataSource;
    private static LocalManager instance;

    static {
        loadProperties();
        commonDataSource = new HikariDataSource(createHikariConfig("NroBaKhi-CommonPool", commonConfig));
        serverDataSource = new HikariDataSource(createHikariConfig("NroBaKhi-ServerPool", serverConfig));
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
        return commonDataSource.getConnection();
    }

    /**
     * Kết nối tới DB riêng từng server (nrobakhi_sv1: player, clan, shop_ky_gui, super_rank, history_transaction...).
     */
    public static Connection getServerConnection() throws SQLException {
        return serverDataSource.getConnection();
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
        if (commonDataSource != null && !commonDataSource.isClosed()) {
            commonDataSource.close();
        }
        if (serverDataSource != null && !serverDataSource.isClosed()) {
            serverDataSource.close();
        }
    }

    private static void loadProperties() {
        Properties properties = new Properties();
        try (FileInputStream fis = new FileInputStream(CONFIG_FILE)) {
            properties.load(fis);

            String legacyDriver = getProp(properties, "database.driver", DEFAULT_DRIVER);
            String legacyHost = getProp(properties, "database.host", "localhost");
            String legacyPort = getProp(properties, "database.port", "3306");
            String legacyName = getProp(properties, "database.name", "nrobakhi_sv1");
            String legacyUser = getProp(properties, "database.user", "root");
            String legacyPass = getProp(properties, "database.pass", "");
            int legacyMin = parseInt(getProp(properties, "database.min", "2"), 2);
            int legacyMax = parseInt(getProp(properties, "database.max", "10"), 10);
            long legacyLifetime = parseLong(getProp(properties, "database.lifetime", "1800000"), 1800000L);

            commonConfig = new DbPoolConfig(
                    normalizeDriver(getProp(properties, "db.common.driver", legacyDriver)),
                    getProp(properties, "db.common.host", legacyHost),
                    getProp(properties, "db.common.port", legacyPort),
                    getProp(properties, "db.common.name", "nrobakhi_common"),
                    getProp(properties, "db.common.user", legacyUser),
                    getProp(properties, "db.common.pass", legacyPass),
                    parseInt(getProp(properties, "db.common.min", String.valueOf(legacyMin)), legacyMin),
                    parseInt(getProp(properties, "db.common.max", String.valueOf(legacyMax)), legacyMax),
                    parseLong(getProp(properties, "db.common.lifetime", String.valueOf(legacyLifetime)), legacyLifetime)
            );

            serverConfig = new DbPoolConfig(
                    normalizeDriver(getProp(properties, "db.server.driver", legacyDriver)),
                    getProp(properties, "db.server.host", legacyHost),
                    getProp(properties, "db.server.port", legacyPort),
                    getProp(properties, "db.server.name", legacyName),
                    getProp(properties, "db.server.user", legacyUser),
                    getProp(properties, "db.server.pass", legacyPass),
                    parseInt(getProp(properties, "db.server.min", String.valueOf(legacyMin)), legacyMin),
                    parseInt(getProp(properties, "db.server.max", String.valueOf(legacyMax)), legacyMax),
                    parseLong(getProp(properties, "db.server.lifetime", String.valueOf(legacyLifetime)), legacyLifetime)
            );

            LOG_QUERY = Boolean.parseBoolean(getProp(properties, "db.log",
                    getProp(properties, "database.log", "false")));

            Logger.log(Logger.GREEN, "Successfully loaded DB properties (common="
                    + commonConfig.dbName + ", server=" + serverConfig.dbName + ")!\n");
        } catch (IOException | NumberFormatException ex) {
            Logger.log(Logger.RED, "Không thể load file Config.properties: " + ex.getMessage() + "\n");
            throw new IllegalStateException("Failed to load database configuration from " + CONFIG_FILE, ex);
        } finally {
            properties.clear();
        }
    }

    private static String getProp(Properties props, String key, String defaultValue) {
        String val = props.getProperty(key);
        return val != null ? val.trim() : defaultValue;
    }

    private static String normalizeDriver(String driver) {
        if (driver == null || driver.isEmpty() || "com.mysql.jdbc.Driver".equals(driver)) {
            return DEFAULT_DRIVER;
        }
        return driver;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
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

    private static HikariConfig createHikariConfig(String poolName, DbPoolConfig cfg) {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName(cfg.driver);
        config.setJdbcUrl(String.format(
                "jdbc:mysql://%s:%s/%s?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh",
                cfg.host, cfg.port, cfg.dbName));
        config.setUsername(cfg.user);
        config.setPassword(cfg.password);
        config.setMinimumIdle(cfg.minConn);
        config.setMaximumPoolSize(cfg.maxConn);
        config.setMaxLifetime(cfg.maxLifetime);
        config.setPoolName(poolName);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        return config;
    }

    private record DbPoolConfig(
            String driver,
            String host,
            String port,
            String dbName,
            String user,
            String password,
            int minConn,
            int maxConn,
            long maxLifetime
    ) {
    }
}
