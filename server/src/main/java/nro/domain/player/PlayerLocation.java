package nro.domain.player;

/**
 * Vị trí hiện tại của nhân vật trong thế giới game.
 */
public final class PlayerLocation {

    private volatile int mapId;
    private volatile int zoneId;
    private volatile int x;
    private volatile int y;
    private volatile long lastMoveMs;

    public PlayerLocation(int mapId, int x, int y) {
        this.mapId = mapId;
        this.zoneId = 0;
        this.x = x;
        this.y = y;
        this.lastMoveMs = System.currentTimeMillis();
    }

    public int mapId() {
        return mapId;
    }

    public int zoneId() {
        return zoneId;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public long lastMoveMs() {
        return lastMoveMs;
    }

    public void updatePosition(int x, int y) {
        this.x = x;
        this.y = y;
        this.lastMoveMs = System.currentTimeMillis();
    }

    public void relocate(int mapId, int zoneId, int x, int y) {
        this.mapId = mapId;
        this.zoneId = zoneId;
        this.x = x;
        this.y = y;
        this.lastMoveMs = System.currentTimeMillis();
    }
}
