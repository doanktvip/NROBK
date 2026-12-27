package nro.consts;

/**
 * Constants for SideTask and ClanTask difficulty tiers and daily limits.
 * Main task progression is 100% data-driven via {@code task_main_template.code}
 * and {@code task_sub_template}.
 */
public final class ConstTask {

    private ConstTask() {
    }

    // Side task / clan task difficulty levels
    public static final byte EASY = 0;
    public static final byte NORMAL = 1;
    public static final byte HARD = 2;
    public static final byte VERY_HARD = 3;
    public static final byte HELL = 4;

    // Fallback gold reward per difficulty level
    public static final int GOLD_EASY = 5000;
    public static final int GOLD_NORMAL = 20000;
    public static final int GOLD_HARD = 50000;
    public static final int GOLD_VERY_HARD = 200000;
    public static final int GOLD_HELL = 25;

    // Daily task limits
    public static final byte MAX_SIDE_TASK = 10;
    public static final byte MAX_CLAN_TASK = 5;
}
