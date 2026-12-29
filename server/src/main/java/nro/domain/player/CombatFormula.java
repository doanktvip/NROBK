package nro.domain.player;

/**
 * Pure, deterministic combat math formulas (no I/O, no RNG, no side effects).
 * <p>
 * Centralizes critical rate/damage, dodge vs. accuracy, true-damage conversion,
 * armor with penetration, percentage damage reduction, and CC duration reduction
 * so {@link NPoint}, {@link Player}, bosses, and unit tests share a single source of truth.
 */
public final class CombatFormula {

    public static final int MIN_CC_DURATION_MS = 500;

    public record DamageSplit(long normalDamage, long trueDamage) {
    }

    private CombatFormula() {
    }

    public static int clamp(int value, int min, int max) {
        return Math.min(Math.max(value, min), max);
    }

    /**
     * Effective critical hit chance (%) before rolling RNG.
     * Guaranteed-crit skill states (DCTT, Ấn Trói, Intrinsic 25) return 100%;
     * otherwise defender's {@code tlNeChiMang} (opt 16) is subtracted directly from attacker's crit rate.
     */
    public static int calcEffectiveCrit(int critPct, int targetCritDodgePct, boolean guaranteedCrit) {
        if (guaranteedCrit) {
            return StatCalculator.MAX_CRIT_PERCENT;
        }
        int attackerCrit = clamp(critPct, 0, StatCalculator.MAX_CRIT_PERCENT);
        int defenderCritDodge = clamp(targetCritDodgePct, 0, StatCalculator.MAX_CRIT_DODGE_PERCENT);
        return clamp(attackerCrit - defenderCritDodge, 0, StatCalculator.MAX_CRIT_PERCENT);
    }

    /**
     * Critical damage multiplier: base x2 scaled linearly by {@code critDamageBonusPct} (opt 3).
     */
    public static long calcCritDamage(long baseDamage, int critDamageBonusPct) {
        if (baseDamage <= 0L) {
            return 0L;
        }
        long bonus = Math.max(0, critDamageBonusPct);
        return (baseDamage * 2L) * (100L + bonus) / 100L;
    }

    /**
     * Effective dodge chance (%) for a single dodge roll:
     * {@code clamp(min(maxDodgePct, baseDodge + max(xinbatoSelf, xinbatoBuff)) - attackerAccuracy, 0, maxDodgePct)}.
     */
    public static int calcEffectiveDodge(
            int baseDodgePct,
            int xinbatoSelfPct,
            int xinbatoBuffPct,
            int attackerAccuracyPct,
            int maxDodgePct) {
        int cap = Math.max(0, maxDodgePct);
        int xinbato = Math.max(Math.max(0, xinbatoSelfPct), Math.max(0, xinbatoBuffPct));
        int totalDodge = Math.min(cap, Math.max(0, baseDodgePct) + xinbato);
        int accuracy = Math.max(0, attackerAccuracyPct);
        return clamp(totalDodge - accuracy, 0, cap);
    }

    /**
     * Converts a percentage of raw damage into true damage (opt 27).
     * {@code piercing == true} converts 100% into true damage without ever exceeding rawDamage.
     */
    public static DamageSplit splitTrueDamage(long rawDamage, int trueDamagePct, boolean piercing) {
        if (rawDamage <= 0L) {
            return new DamageSplit(0L, 0L);
        }
        int pct = piercing
                ? StatCalculator.MAX_TRUE_DAMAGE_PERCENT
                : clamp(trueDamagePct, 0, StatCalculator.MAX_TRUE_DAMAGE_PERCENT);
        long trueDamage = rawDamage * pct / 100L;
        long normalDamage = rawDamage - trueDamage;
        return new DamageSplit(normalDamage, trueDamage);
    }

    /**
     * Effective armor after applying attacker's armor penetration (opt 5):
     * {@code defEff = def * (100 - clamp(pen, 0, 100)) / 100}.
     */
    public static long calcEffectiveDefense(long defenderDef, int armorPenPct) {
        long def = Math.max(0L, defenderDef);
        int pen = clamp(armorPenPct, 0, StatCalculator.MAX_ARMOR_PENETRATION_PERCENT);
        return def * (100L - pen) / 100L;
    }

    /**
     * Applies penetrated armor to the normal (non-true) damage portion.
     * Returns {@code 0} when {@code normalDamage <= 0} so 100% true damage is never inflated by a minimum-1 floor.
     */
    public static long applyArmorWithPenetration(long normalDamage, long defenderDef, int armorPenPct) {
        if (normalDamage <= 0L) {
            return 0L;
        }
        long defEff = calcEffectiveDefense(defenderDef, armorPenPct);
        return Math.max(1L, normalDamage - defEff);
    }

    /**
     * Applies general percentage damage reduction (opt 26) and, when attacked by a mob,
     * mob-specific damage reduction (opt 111), both capped at 80% with a minimum damage floor of 1.
     */
    public static long applyDamageReduction(
            long damage,
            int generalReducePct,
            int mobReducePct,
            boolean isMobAttack) {
        if (damage <= 0L) {
            return 0L;
        }
        long result = damage;
        int generalPct = clamp(generalReducePct, 0, StatCalculator.MAX_REDUCE_DAMAGE_PERCENT);
        if (generalPct > 0) {
            result = Math.max(1L, result * (100L - generalPct) / 100L);
        }
        if (isMobAttack) {
            int mobPct = clamp(mobReducePct, 0, StatCalculator.MAX_REDUCE_MOB_DAMAGE_PERCENT);
            if (mobPct > 0) {
                result = Math.max(1L, result * (100L - mobPct) / 100L);
            }
        }
        return result;
    }

    /**
     * Full defensive pipeline (Steps 3 -> 4 -> 5):
     * split true damage -> apply armor &amp; penetration to normal portion -> apply % DR to normal portion -> add true damage back.
     */
    public static long computeDefenseDamage(
            long rawDamage,
            long defenderDef,
            int armorPenPct,
            int trueDamagePct,
            boolean piercing,
            int generalReducePct,
            int mobReducePct,
            boolean isMobAttack) {
        if (rawDamage <= 0L) {
            return 0L;
        }
        DamageSplit split = splitTrueDamage(rawDamage, trueDamagePct, piercing);
        long afterArmor = applyArmorWithPenetration(split.normalDamage(), defenderDef, armorPenPct);
        long afterReduce = applyDamageReduction(afterArmor, generalReducePct, mobReducePct, isMobAttack);
        return afterReduce + split.trueDamage();
    }

    /**
     * Reduces crowd-control duration (opt 35), capped at {@link StatCalculator#MAX_CC_REDUCE_PERCENT} (80%)
     * with a hard minimum floor of {@value #MIN_CC_DURATION_MS} ms.
     */
    public static int applyCcReduction(int baseTimeMs, int ccReducePct) {
        if (baseTimeMs <= 0 || ccReducePct <= 0) {
            return baseTimeMs;
        }
        int pct = clamp(ccReducePct, 0, StatCalculator.MAX_CC_REDUCE_PERCENT);
        return Math.max(MIN_CC_DURATION_MS, (int) (baseTimeMs * (100L - pct) / 100L));
    }
}
