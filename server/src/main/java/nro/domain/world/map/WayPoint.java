package nro.domain.world.map;

import nro.domain.event.EventManager;

public class WayPoint {

    public short minX;

    public short minY;

    public short maxX;

    public short maxY;

    public boolean isEnter;

    public boolean isOffline;

    public String name;

    public int goMap;

    public short goX;

    public short goY;

    public String eventCode;

    public boolean isActiveForEvent() {
        return eventCode == null || eventCode.isBlank() || EventManager.isEventActive(eventCode);
    }
}
