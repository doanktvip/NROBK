package nro.domain.player;

import java.util.List;

/**
 * Một vật phẩm trong ô trang bị `items_body` (templateId == -1 biểu thị ô trống).
 */
public record EquippedItem(
        int templateId,
        int quantity,
        List<ItemOption> options,
        long createTime
) {
    public EquippedItem {
        options = options != null ? List.copyOf(options) : List.of();
    }

    public static EquippedItem empty() {
        return new EquippedItem(-1, 0, List.of(), System.currentTimeMillis());
    }

    public static EquippedItem empty(long createTime) {
        return new EquippedItem(-1, 0, List.of(), createTime);
    }

    public boolean isPresent() {
        return templateId >= 0 && quantity > 0;
    }
}
