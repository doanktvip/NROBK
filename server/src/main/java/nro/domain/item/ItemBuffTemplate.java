package nro.domain.item;

/**
 * Immutable definition loaded from {@code nrobakhi_common.item_buff_template}.
 * Covers timed consumable buff/utility items ({@code item_template.type = 17}).
 */
public record ItemBuffTemplate(
        short itemId,
        String buffGroup,
        int durationSec,
        boolean active) {

    public static final String GROUP_NONE = "NONE";

    public ItemBuffTemplate {
        buffGroup = (buffGroup == null || buffGroup.isBlank())
                ? GROUP_NONE
                : buffGroup.trim().toUpperCase();
        durationSec = Math.max(0, durationSec);
    }

    /** Returns {@code true} if this buff belongs to an exclusive group (at most 1 active per group). */
    public boolean isExclusiveGroup() {
        return !GROUP_NONE.equals(buffGroup);
    }

    public long durationMillis() {
        return durationSec * 1000L;
    }
}
