package nro.db.pool;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import nro.utils.Logger;

/**
 * HikariCP pool dedicated to {@code nrobakhi_sv1} (player, clan, shop_ky_gui, super_rank, history_transaction).
 */
public final class ServerDataSource {

    private static final String POOL_NAME = "NroBaKhi-ServerPool";
    private static final DbPoolConfig CONFIG;
    private static final HikariDataSource DATA_SOURCE;

    static {
        Properties props = DbPoolConfig.loadPropertiesFile();
        String legacyName = DbPoolConfig.getProp(props, "database.name", "nrobakhi_sv1");
        CONFIG = DbPoolConfig.fromProperties(props, "db.server", legacyName);
        DATA_SOURCE = new HikariDataSource(CONFIG.toHikariConfig(POOL_NAME));
        Logger.log(Logger.GREEN, "Initialized " + POOL_NAME + " (db=" + CONFIG.dbName() + ")\n");
    }

    private ServerDataSource() {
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
