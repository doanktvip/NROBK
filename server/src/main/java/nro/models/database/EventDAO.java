package nro.models.database;

import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventDAO {

    private static final Logger LOG = LoggerFactory.getLogger(EventDAO.class);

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

    public static void loadInternationalWomensDayEvent() {
        LOG.warn("Skip loading legacy event JSON data: table `nrobakhi_common.event` uses (id, name, title, is_active) without `data` column.");
    }

    public static void save() {
        LOG.warn("Skip saving legacy event JSON data: table `nrobakhi_common.event` does not have `data` column.");
    }
}
