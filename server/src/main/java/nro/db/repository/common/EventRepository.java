package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import nro.db.EventDAO;

/**
 * Repository for event & notification tables in {@code nrobakhi_common} ({@code notify}, event state).
 */
public final class EventRepository {

    private static final String SELECT_NOTIFY =
            "SELECT name, text FROM notify ORDER BY id DESC";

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
        EventDAO.loadInternationalWomensDayEvent();
    }
}
