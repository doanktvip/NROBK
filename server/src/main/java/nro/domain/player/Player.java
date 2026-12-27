package nro.domain.player;

import nro.domain.world.Zone;
import nro.network.GameSession;

import java.util.Objects;

/**
 * Thực thể nhân vật gọn nhẹ cho Công đoạn 2 (đăng nhập, vào map, di chuyển, chat, ngoại hình).
 */
public final class Player {

    private final int id;
    private final int accountId;
    private final String name;
    private final int gender;
    private final int clanId;
    private final PlayerLocation location;
    private final PlayerStats stats;
    private final PlayerCurrency currency;
    private final BodyEquipment body;

    private volatile int taskId;
    private volatile int subTask;
    private volatile int subTaskCount;
    private volatile long taskTime;
    private volatile int head;
    private volatile int bodyPart = -1;
    private volatile int legPart = -1;
    private volatile int flagBagId = -1;
    private volatile GameSession session;
    private volatile Zone zone;

    public Player(
            int id,
            int accountId,
            String name,
            int head,
            int gender,
            int clanId,
            int taskId,
            int subTask,
            PlayerLocation location,
            PlayerStats stats,
            PlayerCurrency currency,
            BodyEquipment body) {
        this.id = id;
        this.accountId = accountId;
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.head = head;
        this.gender = gender;
        this.clanId = clanId;
        this.taskId = taskId;
        this.subTask = subTask;
        this.taskTime = System.currentTimeMillis();
        this.location = Objects.requireNonNull(location, "location must not be null");
        this.stats = Objects.requireNonNull(stats, "stats must not be null");
        this.currency = Objects.requireNonNull(currency, "currency must not be null");
        this.body = body != null ? body : new BodyEquipment();
    }

    public int id() { return id; }
    public int accountId() { return accountId; }
    public String name() { return name; }
    public int head() { return head; }
    public void setHead(int head) { this.head = head; }
    public int gender() { return gender; }
    public int clanId() { return clanId; }
    public int taskId() { return taskId; }
    public int subTask() { return subTask; }
    public int subTaskCount() { return subTaskCount; }
    public long taskTime() { return taskTime; }
    public void setTaskTime(long taskTime) { this.taskTime = taskTime; }
    public void setSubTaskCount(int count) { this.subTaskCount = Math.max(0, count); }

    public synchronized int incrementSubTaskCount(int delta) {
        this.subTaskCount = Math.max(0, this.subTaskCount + delta);
        this.taskTime = System.currentTimeMillis();
        return this.subTaskCount;
    }

    public synchronized void advanceSubTask() {
        this.subTask++;
        this.subTaskCount = 0;
        this.taskTime = System.currentTimeMillis();
    }

    public synchronized void advanceTaskMain() {
        this.taskId++;
        this.subTask = 0;
        this.subTaskCount = 0;
        this.taskTime = System.currentTimeMillis();
    }

    public PlayerLocation location() { return location; }
    public PlayerStats stats() { return stats; }
    public PlayerCurrency currency() { return currency; }
    public BodyEquipment body() { return body; }
    public int bodyPart() { return bodyPart; }
    public void setBodyPart(int bodyPart) { this.bodyPart = bodyPart; }
    public int legPart() { return legPart; }
    public void setLegPart(int legPart) { this.legPart = legPart; }
    public int flagBagId() { return flagBagId; }
    public void setFlagBagId(int flagBagId) { this.flagBagId = flagBagId; }

    public GameSession session() {
        return session;
    }

    public void bindSession(GameSession session) {
        this.session = session;
    }

    public void unbindSession() {
        this.session = null;
    }

    public Zone zone() {
        return zone;
    }

    public void setZone(Zone zone) {
        this.zone = zone;
    }

    public static int defaultStartMapForGender(int gender) {
        return switch (gender) {
            case 0 -> 39; // Vách núi Aru (Trái Đất)
            case 1 -> 40; // Vách núi Moori (Namếc)
            case 2 -> 41; // Vách núi Kakarot (Xayda)
            default -> 39;
        };
    }
}
