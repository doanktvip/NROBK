package nro.domain.skill;

import java.util.List;
import nro.domain.boss.Boss;
import nro.domain.boss.dungeon.mabu.Mabu2H;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.utils.Util;

/**
 * O(1) dispatcher for boss-only virtual skills ({@code skillId >= 100}).
 * Keeps boss-specific mechanics decoupled from player skill packets and allows
 * any boss in {@code boss_template.skill_temp_json} to equip these skills.
 */
public final class BossSkillDispatcher {

    private BossSkillDispatcher() {
    }

    /**
     * Executes a boss-only virtual skill if it is off cooldown.
     *
     * @return {@code true} if the skill was executed; {@code false} if it is not a
     *         boss-only skill, is still on cooldown, or is unsupported.
     */
    public static boolean tryExecute(Boss boss, Player target, Skill skill) {
        if (boss == null || skill == null || skill.template == null || !Skill.isBossOnlySkill(skill.template.id)) {
            return false;
        }
        if (!Util.canDoWithTime(skill.lastTimeUseThisSkill, skill.coolDown)) {
            return false;
        }
        boolean executed = switch (skill.template.id) {
            case Skill.BOSS_DEATH_BEAM -> {
                boss.triggerDeathBeam();
                yield true;
            }
            case Skill.BOSS_MABU_EAT -> {
                executeMabuEat(boss);
                yield true;
            }
            case Skill.BOSS_MABU_ATTACK -> {
                executeMabuAttack(boss);
                yield true;
            }
            default -> false;
        };
        if (executed) {
            skill.lastTimeUseThisSkill = System.currentTimeMillis();
        }
        return executed;
    }

    private static void executeMabuEat(Boss boss) {
        if (boss.zone == null || boss.zone.map == null || boss.zone.map.mapId != 127) {
            return;
        }
        List<Player> players = boss.zone.getPlayers();
        int numPlayers = 0;
        for (int i = players.size() - 1; i >= 0; i--) {
            Player pl = players.get(i);
            if (pl == null || pl.isBoss || pl.isDie()) {
                continue;
            }
            if (Util.isTrue(1, 5)) {
                pl.isMabuHold = true;
                Service.gI().sendMabuEat(boss, pl);
                if (boss instanceof Mabu2H mabu) {
                    mabu.maBuEat.add(pl);
                }
                numPlayers++;
            }
        }
        if (numPlayers > 0) {
            boss.chat("Măm măm");
        }
    }

    private static void executeMabuAttack(Boss boss) {
        if (boss.zone == null) {
            return;
        }
        Service.gI().sendMabuAttackSkill(boss);
    }
}
