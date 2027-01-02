package nro.domain.event.list;

import nro.domain.event.Event;

public class LunarNewYear extends Event {

    @Override
    public void npc() {
        createNpc(0, 49, 850, 432);
    }

    @Override
    public void boss() {
        // Event bosses are managed centrally by BossSyncService via boss_template.event_code.
    }
}
