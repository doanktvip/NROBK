package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Repository for event & notification tables in {@code nrobakhi_common} ({@code event}, {@code notify}).
 */
public final class EventRepository {

    private static final Logger LOG = LoggerFactory.getLogger(EventRepository.class);

    private static final String SELECT_NOTIFY =
            "SELECT name, text FROM notify ORDER BY id DESC";

    private static final String SELECT_EVENTS =
            "SELECT id, name, title, is_active FROM event ORDER BY id ASC";

    public record EventTemplate(
            int id,
            String name,
            String title,
            boolean isActive
    ) {
    }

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

    public static List<EventTemplate> loadEvents(Connection commonCon) throws SQLException {
        List<EventTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_EVENTS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String name = rs.getString("name");
                if (name == null || name.isBlank()) {
                    continue;
                }
                list.add(new EventTemplate(
                        rs.getInt("id"),
                        name.trim(),
                        rs.getString("title") != null ? rs.getString("title") : "",
                        rs.getBoolean("is_active")
                ));
            }
        }
        return list;
    }

    public static Map<String, Boolean> loadEventStates(Connection commonCon) throws SQLException {
        Map<String, Boolean> states = new LinkedHashMap<>();
        for (EventTemplate ev : loadEvents(commonCon)) {
            states.put(ev.name().toLowerCase(Locale.ROOT), ev.isActive());
        }
        return states;
    }

    public static void save() {
        LOG.warn("Skip saving legacy event JSON data: table `nrobakhi_common.event` is managed from DB/Web Admin.");
    }
}
