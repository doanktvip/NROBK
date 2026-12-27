package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Repository for event & notification tables in {@code nrobakhi_common} ({@code notify}, event state).
 */
public final class EventRepository {

    private static final Logger LOG = LoggerFactory.getLogger(EventRepository.class);

    private static final String SELECT_NOTIFY =
            "SELECT name, text FROM notify ORDER BY id DESC";

    @Setter
    @Getter
    private static long remainingTimeToIncreasePotentialAndPower = 0;
    @Setter
    @Getter
    private static long remainingTimeToIncreaseHP = 0;
    @Setter
    @Getter
    private static long remainingTimeToIncreaseMP = 0;
    @Setter
    @Getter
    private static long remainingTimeToIncreaseDame = 0;

    private EventRepository() {
    }

    public static List<String> loadNotifications(Connection commonCon) throws SQLException {
        List<String> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_NOTIFY);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("name") + "<>" + rs.getString("text"));
            }
        }
        return list;
    }

    public static void loadInternationalWomensDayEvent() {
        LOG.warn("Skip loading legacy event JSON data: table `nrobakhi_common.event` uses (id, name, title, is_active) without `data` column.");
    }

    public static void save() {
        LOG.warn("Skip saving legacy event JSON data: table `nrobakhi_common.event` does not have `data` column.");
    }
}
