package nro.domain.event.list;

import nro.domain.event.Event;

public class Halloween extends Event {

    @Override
    public void npc() {
    }

    @Override
    public void boss() {
        // Event bosses are managed centrally by BossSyncService via boss_template.event_code.
    }
}
