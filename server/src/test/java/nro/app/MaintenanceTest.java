package nro.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MaintenanceTest {

    @AfterEach
    void tearDown() {
        Maintenance.gI().cancel();
        Maintenance.isRunning = false;
    }

    @Test
    void buildAnnouncementMilestonesFor60SecondsReturns10EvenMarks() {
        Set<Integer> milestones = Maintenance.buildAnnouncementMilestones(60);
        assertEquals(10, milestones.size());
        assertEquals(List.of(60, 54, 48, 42, 36, 30, 24, 18, 12, 6), List.copyOf(milestones));
    }

    @Test
    void buildAnnouncementMilestonesFor1800SecondsReturns10MarksEvery180s() {
        Set<Integer> milestones = Maintenance.buildAnnouncementMilestones(1800);
        assertEquals(10, milestones.size());
        assertEquals(List.of(1800, 1620, 1440, 1260, 1080, 900, 720, 540, 360, 180), List.copyOf(milestones));
    }

    @Test
    void buildAnnouncementMilestonesHandlesNonMultipleAndSmallDurations() {
        Set<Integer> m95 = Maintenance.buildAnnouncementMilestones(95);
        assertEquals(10, m95.size(), "95s must produce 10 unique milestones");

        Set<Integer> m5 = Maintenance.buildAnnouncementMilestones(5);
        assertEquals(5, m5.size());
        assertEquals(List.of(5, 4, 3, 2, 1), List.copyOf(m5));
    }

    @Test
    void formatRemainingTimeFormatsMinutesAndSecondsCleanly() {
        assertEquals("30 phút", Maintenance.formatRemainingTime(1800));
        assertEquals("1 phút 35 giây", Maintenance.formatRemainingTime(95));
        assertEquals("6 giây", Maintenance.formatRemainingTime(6));
    }

    @Test
    void startOrUpdateSecondsAndCancelWorkDynamicallyWithoutSettingIsRunning() {
        Maintenance maintenance = Maintenance.gI();

        maintenance.startOrUpdateSeconds(600);
        assertTrue(maintenance.isCountdownActive());
        assertEquals(600, maintenance.getTotalSeconds());
        assertFalse(Maintenance.isRunning, "isRunning must remain false during countdown");

        // Dynamically reschedule to 1800s without IllegalThreadStateException
        maintenance.startOrUpdateSeconds(1800);
        assertTrue(maintenance.isCountdownActive());
        assertEquals(1800, maintenance.getTotalSeconds());
        assertFalse(Maintenance.isRunning);

        // Cancel cleanly
        assertTrue(maintenance.cancel());
        assertFalse(maintenance.isCountdownActive());
        assertEquals(0, maintenance.getRemainingSeconds());
        assertEquals(0, maintenance.getTotalSeconds());
        assertFalse(Maintenance.isRunning);

        // Second cancel returns false
        assertFalse(maintenance.cancel());
    }
}
