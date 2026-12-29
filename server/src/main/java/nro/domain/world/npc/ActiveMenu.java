package nro.domain.world.npc;

import java.util.List;
import java.util.function.Consumer;
import nro.domain.player.Player;

/**
 * Immutable snapshot of the currently open fluent {@link NpcMenu} for a single {@link Player}.
 * Stored per-session on {@code player.idMark} and consumed one-shot in {@code MenuController}.
 */
public final class ActiveMenu {

    private final int npcTempId;
    private final Npc sourceNpc;
    private final List<Consumer<Player>> actions;

    public ActiveMenu(int npcTempId, Npc sourceNpc, List<Consumer<Player>> actions) {
        this.npcTempId = npcTempId;
        this.sourceNpc = sourceNpc;
        this.actions = (actions == null) ? List.of() : List.copyOf(actions);
    }

    public int getNpcTempId() {
        return npcTempId;
    }

    public Npc getSourceNpc() {
        return sourceNpc;
    }

    public int size() {
        return actions.size();
    }

    public boolean matchesNpc(int npcId) {
        return this.npcTempId == npcId;
    }

    /**
     * Returns the action at {@code select}, or {@code null} if {@code select} is out of bounds.
     */
    public Consumer<Player> getAction(int select) {
        if (select < 0 || select >= actions.size()) {
            return null;
        }
        return actions.get(select);
    }
}
