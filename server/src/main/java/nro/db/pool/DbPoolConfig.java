package nro.db.pool;

import com.zaxxer.hikari.HikariConfig;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;
import nro.utils.Logger;

public record DbPoolConfig(
        String driver,
        String host,
        String port,
        String dbName,
        String user,
        String password,
        int minConn,
        int maxConn,
        long maxLifetime,
        String sslMode
) {

    public static final String CONFIG_FILE = "Config.properties";
    public static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";
    public static final long DEFAULT_CONNECTION_TIMEOUT_MS = 10_000L;
    public static final long DEFAULT_LEAK_DETECTION_MS = 30_000L;

    public DbPoolConfig(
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
        this(driver, host, port, dbName, user, password, minConn, maxConn, maxLifetime, "PREFERRED");
    }

    public static Properties loadPropertiesFile() {
        Properties properties = new Properties();
        try (FileInputStream fis = new FileInputStream(CONFIG_FILE)) {
            properties.load(fis);
            return properties;
        } catch (IOException ex) {
            Logger.log(Logger.RED, "Không thể load file Config.properties: " + ex.getMessage() + "\n");
            throw new IllegalStateException("Failed to load database configuration from " + CONFIG_FILE, ex);
        }
    }

    public static DbPoolConfig fromProperties(Properties properties, String prefix, String defaultDbName) {
        String legacyDriver = getProp(properties, "database.driver", DEFAULT_DRIVER);
        String legacyHost = getProp(properties, "database.host", "localhost");
        String legacyPort = getProp(properties, "database.port", "3306");
        String legacyUser = getProp(properties, "database.user", "root");
        String legacyPass = getProp(properties, "database.pass", "");
        int legacyMin = parseInt(getProp(properties, "database.min", "2"), 2);
        int legacyMax = parseInt(getProp(properties, "database.max", "10"), 10);
        long legacyLifetime = parseLong(getProp(properties, "database.lifetime", "1800000"), 1800000L);
        String legacySslMode = getProp(properties, "database.sslMode", "PREFERRED");

        return new DbPoolConfig(
                normalizeDriver(getProp(properties, prefix + ".driver", legacyDriver)),
                getProp(properties, prefix + ".host", legacyHost),
                getProp(properties, prefix + ".port", legacyPort),
                getProp(properties, prefix + ".name", defaultDbName),
                getProp(properties, prefix + ".user", legacyUser),
                getProp(properties, prefix + ".pass", legacyPass),
                parseInt(getProp(properties, prefix + ".min", String.valueOf(legacyMin)), legacyMin),
                parseInt(getProp(properties, prefix + ".max", String.valueOf(legacyMax)), legacyMax),
                parseLong(getProp(properties, prefix + ".lifetime", String.valueOf(legacyLifetime)), legacyLifetime),
                getProp(properties, prefix + ".sslMode", legacySslMode)
        );
    }

    public HikariConfig toHikariConfig(String poolName) {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName(driver);
        String resolvedSslMode = (sslMode == null || sslMode.isBlank()) ? "PREFERRED" : sslMode;
        config.setJdbcUrl(String.format(
                "jdbc:mysql://%s:%s/%s?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh&sslMode=%s",
                host, port, dbName, resolvedSslMode));
        config.setUsername(user);
        config.setPassword(password);
        config.setMinimumIdle(minConn);
        config.setMaximumPoolSize(maxConn);
        config.setMaxLifetime(maxLifetime);
        config.setConnectionTimeout(DEFAULT_CONNECTION_TIMEOUT_MS);
        config.setLeakDetectionThreshold(DEFAULT_LEAK_DETECTION_MS);
        config.setPoolName(poolName);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        return config;
    }

    public static String getProp(Properties props, String key, String defaultValue) {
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
}
