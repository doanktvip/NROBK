package nro.db.pool;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import nro.utils.Logger;

/**
 * HikariCP pool dedicated to {@code nrobakhi_common} (templates, accounts, giftcodes, game configs).
 */
public final class CommonDataSource {

    private static final String POOL_NAME = "NroBaKhi-CommonPool";
    private static final DbPoolConfig CONFIG;
    private static final HikariDataSource DATA_SOURCE;

    static {
        Properties props = DbPoolConfig.loadPropertiesFile();
        CONFIG = DbPoolConfig.fromProperties(props, "db.common", "nrobakhi_common");
        DATA_SOURCE = new HikariDataSource(CONFIG.toHikariConfig(POOL_NAME));
        Logger.log(Logger.GREEN, "Initialized " + POOL_NAME + " (db=" + CONFIG.dbName() + ")\n");
    }

    private CommonDataSource() {
    }

    public static Connection getConnection() throws SQLException {
        return DATA_SOURCE.getConnection();
    }

    public static String getDatabaseName() {
        return CONFIG.dbName();
    }

    public static void close() {
        if (!DATA_SOURCE.isClosed()) {
            DATA_SOURCE.close();
        }
    }
}
