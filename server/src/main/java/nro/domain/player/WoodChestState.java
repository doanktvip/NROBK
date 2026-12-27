package nro.domain.player;

import java.util.ArrayList;
import java.util.List;
import nro.domain.item.Item;

/**
 * Persisted state mapped 1-1 to {@code nrobakhi_sv1.player.ruonggo}.
 */
public class WoodChestState {

    public int levelWoodChest;
    public long goldChallenge;
    public long rubyChallenge;
    public long lastTimeRewardWoodChest;
    public List<Item> itemsWoodChest = new ArrayList<>();
    public int indexWoodChest;

    public WoodChestState() {
    }

    public void dispose() {
        if (itemsWoodChest != null) {
            itemsWoodChest.clear();
            itemsWoodChest = null;
        }
    }
}
