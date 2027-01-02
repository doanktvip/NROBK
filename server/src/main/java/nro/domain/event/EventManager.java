package nro.domain.event;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import nro.db.repository.common.EventRepository.EventTemplate;
import nro.domain.event.list.Christmas;
import nro.domain.event.list.Default;
import nro.domain.event.list.Halloween;
import nro.domain.event.list.HungVuong;
import nro.domain.event.list.InternationalWomensDay;
import nro.domain.event.list.LunarNewYear;
import nro.domain.event.list.TopUp;
import nro.domain.event.list.TrungThu;

public class EventManager {

    private static EventManager instance;

    private static final ConcurrentHashMap<String, Boolean> ACTIVE_EVENTS = new ConcurrentHashMap<>();
    private static final List<EventTemplate> EVENT_TEMPLATES = new CopyOnWriteArrayList<>();

    public static final Set<String> FIXED_EVENT_CODES = Set.of(
            "luna_new_year",
            "international_womens_day",
            "hung_vuong",
            "national_holiday",
            "trung_thu",
            "halloween",
            "christ_mas"
    );

    public static volatile boolean LUNNAR_NEW_YEAR = false;
    public static volatile boolean INTERNATIONAL_WOMANS_DAY = false;
    public static volatile boolean CHRISTMAS = false;
    public static volatile boolean HALLOWEEN = false;
    public static volatile boolean HUNG_VUONG = false;
    public static volatile boolean NATIONAL_HOLIDAY = false;
    public static volatile boolean TRUNG_THU = false;
    public static volatile boolean TOP_UP = true;

    public static EventManager gI() {
        if (instance == null) {
            instance = new EventManager();
        }
        return instance;
    }

    public static void syncFromDb(List<EventTemplate> templates) {
        ACTIVE_EVENTS.clear();
        EVENT_TEMPLATES.clear();
        if (templates != null) {
            EVENT_TEMPLATES.addAll(templates);
            for (EventTemplate tpl : templates) {
                if (tpl != null && tpl.name() != null && !tpl.name().isBlank()) {
                    ACTIVE_EVENTS.put(tpl.name().trim().toLowerCase(Locale.ROOT), tpl.isActive());
                }
            }
        }
        LUNNAR_NEW_YEAR = isEventActive("luna_new_year");
        INTERNATIONAL_WOMANS_DAY = isEventActive("international_womens_day");
        CHRISTMAS = isEventActive("christ_mas");
        HALLOWEEN = isEventActive("halloween");
        HUNG_VUONG = isEventActive("hung_vuong");
        NATIONAL_HOLIDAY = isEventActive("national_holiday");
        TRUNG_THU = isEventActive("trung_thu");
        TOP_UP = ACTIVE_EVENTS.containsKey("top_up") ? Boolean.TRUE.equals(ACTIVE_EVENTS.get("top_up")) : true;
    }

    public static boolean isEventActive(String eventCode) {
        if (eventCode == null || eventCode.isBlank()) {
            return true;
        }
        String key = eventCode.trim().toLowerCase(Locale.ROOT);
        Boolean direct = ACTIVE_EVENTS.get(key);
        if (direct != null) {
            return direct;
        }
        // Aliases for minor spelling differences between event_code and nrobakhi_common.event.name
        if ("lunar_new_year".equals(key)) {
            return Boolean.TRUE.equals(ACTIVE_EVENTS.get("luna_new_year"));
        }
        if ("luna_new_year".equals(key)) {
            return Boolean.TRUE.equals(ACTIVE_EVENTS.get("lunar_new_year"));
        }
        if ("christmas".equals(key)) {
            return Boolean.TRUE.equals(ACTIVE_EVENTS.get("christ_mas"));
        }
        if ("christ_mas".equals(key)) {
            return Boolean.TRUE.equals(ACTIVE_EVENTS.get("christmas"));
        }
        return false;
    }

    public static Map<String, Boolean> getActiveEventsSnapshot() {
        return Map.copyOf(ACTIVE_EVENTS);
    }

    public static List<EventTemplate> getEventTemplates() {
        return List.copyOf(EVENT_TEMPLATES);
    }

    public void init() {
        new Default().init();
        if (LUNNAR_NEW_YEAR) {
            new LunarNewYear().init();
        }
        if (INTERNATIONAL_WOMANS_DAY) {
            new InternationalWomensDay().init();
        }
        if (HALLOWEEN) {
            new Halloween().init();
        }
        if (CHRISTMAS) {
            new Christmas().init();
        }
        if (HUNG_VUONG) {
            new HungVuong().init();
        }
        if (TRUNG_THU) {
            new TrungThu().init();
        }
        if (TOP_UP) {
            new TopUp().init();
        }
    }
}
