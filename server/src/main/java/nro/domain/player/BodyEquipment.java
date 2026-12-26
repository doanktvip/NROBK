package nro.domain.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Đóng gói 17 ô trang bị trên người nhân vật (0..16, gồm slot 16 BONG_MO), luôn an toàn biên & không null.
 */
public final class BodyEquipment {

    public static final int MAX_SLOTS = 17;

    private final List<EquippedItem> slots;

    public BodyEquipment() {
        this.slots = new ArrayList<>(MAX_SLOTS);
        for (int i = 0; i < MAX_SLOTS; i++) {
            this.slots.add(EquippedItem.empty());
        }
    }

    public BodyEquipment(List<EquippedItem> initial) {
        this.slots = new ArrayList<>(MAX_SLOTS);
        if (initial != null) {
            int limit = Math.min(initial.size(), MAX_SLOTS);
            for (int i = 0; i < limit; i++) {
                EquippedItem item = initial.get(i);
                this.slots.add(item != null ? item : EquippedItem.empty());
            }
        }
        while (this.slots.size() < MAX_SLOTS) {
            this.slots.add(EquippedItem.empty());
        }
    }

    public synchronized EquippedItem get(BodySlot slot) {
        if (slot == null) {
            return EquippedItem.empty();
        }
        return get(slot.slot());
    }

    public synchronized EquippedItem get(int index) {
        if (index < 0 || index >= MAX_SLOTS) {
            return EquippedItem.empty();
        }
        return slots.get(index);
    }

    public synchronized void set(BodySlot slot, EquippedItem item) {
        if (slot == null) {
            return;
        }
        set(slot.slot(), item);
    }

    public synchronized void set(int index, EquippedItem item) {
        if (index < 0 || index >= MAX_SLOTS) {
            return;
        }
        slots.set(index, item != null ? item : EquippedItem.empty());
    }

    public synchronized boolean has(BodySlot slot) {
        return get(slot).isPresent();
    }

    public synchronized List<EquippedItem> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(slots));
    }

    public int size() {
        return MAX_SLOTS;
    }
}
