package nro.domain.boss;

import nro.domain.player.Player;

/**
 * Generic 100% DB-driven Boss for any {@code boss_template} entry that does not require
 * a specialized Java subclass. Uses stats, skills, maps, phases, chat, and drops directly
 * from {@code boss_template} and {@code boss_drop_template}.
 */
public class GenericDbBoss extends Boss {

    public GenericDbBoss(int bossId, BossData... data) throws Exception {
        super(bossId, data);
    }

    @Override
    public void reward(Player plKill) {
        // Drops are handled DB-first by Boss.handleBossRewards() via boss_drop_template.
    }
}
