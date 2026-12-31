package nro.consts;

/**
 * Standard map types aligned 1-1 with {@code map_template.type} (0..5),
 * {@link ConstMap}, and Web Admin {@code AdminMapRepository::MAP_TYPES}.
 *
 * <p>Provides zero-allocation O(1) lookup via {@link #fromCode(byte)} and
 * centralizes common map policy flags (zone switching, teleportation, visibility,
 * dungeon behavior, clan requirement, and zone allocation strategy).
 */
public enum MapType {

    NORMAL(ConstMap.MAP_NORMAL, true, true, true, false, false, false, false),
    OFFLINE(ConstMap.MAP_OFFLINE, false, false, false, false, false, false, true),
    CLAN(ConstMap.MAP_CLAN, false, false, true, false, true, true, false),
    EVENT(ConstMap.MAP_EVENT, false, false, true, false, false, false, false),
    CLAN_DUNGEON(ConstMap.MAP_CLAN_DUNGEON, false, false, true, true, true, true, false),
    SOLO_DUNGEON(ConstMap.MAP_SOLO_DUNGEON, false, false, true, true, false, true, false);

    private static final MapType[] BY_CODE = values();

    public final byte code;
    public final boolean canChangeZone;
    public final boolean canTeleportToPlayer;
    public final boolean visibleToOthers;
    public final boolean isDungeon;
    public final boolean requiresClan;
    public final boolean dynamicZone;
    public final boolean singleSharedZone;

    MapType(
            byte code,
            boolean canChangeZone,
            boolean canTeleportToPlayer,
            boolean visibleToOthers,
            boolean isDungeon,
            boolean requiresClan,
            boolean dynamicZone,
            boolean singleSharedZone
    ) {
        this.code = code;
        this.canChangeZone = canChangeZone;
        this.canTeleportToPlayer = canTeleportToPlayer;
        this.visibleToOthers = visibleToOthers;
        this.isDungeon = isDungeon;
        this.requiresClan = requiresClan;
        this.dynamicZone = dynamicZone;
        this.singleSharedZone = singleSharedZone;
    }

    /**
     * O(1) zero-allocation lookup by {@code map_template.type} byte code.
     * Falls back safely to {@link #NORMAL} if the code is out of {@code 0..5}.
     */
    public static MapType fromCode(byte code) {
        int idx = code;
        if (idx >= 0 && idx < BY_CODE.length) {
            return BY_CODE[idx];
        }
        return NORMAL;
    }
}
