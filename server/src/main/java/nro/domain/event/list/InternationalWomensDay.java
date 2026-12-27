package nro.domain.event.list;

import nro.domain.event.Event;
import nro.db.repository.common.EventRepository;

public class InternationalWomensDay extends Event {

    @Override
    public void init() {
        super.init();
        EventRepository.loadInternationalWomensDayEvent();
    }

    @Override
    public void npc() {
    }
}
