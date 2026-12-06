package org.bitwisemadness.dragonminezlightmans.loot;

/**
 * The drop stat scaling curve (issue #17), pure: how a dying mob's power
 * turns into a multiplier on its rolled coin worth. Two drivers, one
 * clamp - DragonMineZ's own battle power for mobs its systems manage
 * ({@code MobBattlePowerHelper.calculate}), vanilla health and attack for
 * everything else - both bounded by the config's min/max so no curve can
 * run away. Free of Minecraft classes so the unit suite pins both
 * drivers, the baseline and the clamps without a game runtime;
 * {@link CoinDropRewrite} reads the entity and applies the result.
 *
 * <p>The battle-power baseline is 100, the series' peak-human scale: a
 * 100-power mob drops exactly what it rolls today, a 1,000-power elite
 * rolls four times over (the default cap), a 25-power weakling a quarter
 * (the default floor).</p>
 */
public final class DropScaling {

    /** Battle power that maps to x1.0 - the series' peak-human scale. */
    public static final double BATTLE_POWER_BASELINE = 100.0;

    /** Weight of health in the vanilla driver: a mob's bulk dominates. */
    private static final double HEALTH_WEIGHT = 0.7;

    /** Weight of attack in the vanilla driver. */
    private static final double ATTACK_WEIGHT = 0.3;

    /** A vanilla mob of this health is the x1.0 reference. */
    private static final double BASELINE_HEALTH = 20.0;

    /** A vanilla mob of this attack is the x1.0 reference. */
    private static final double BASELINE_ATTACK = 2.0;

    private DropScaling() {
    }

    /**
     * The multiplier for a DMZ-managed mob from its battle power.
     *
     * @param battlePower the mob's calculated battle power (>= 0)
     * @param min         the configured floor
     * @param max         the configured ceiling
     * @return power / 100, clamped into [min, max]
     */
    public static double fromBattlePower(long battlePower, double min, double max) {
        double power = Math.max(0.0D, battlePower);
        return clamp(power / BATTLE_POWER_BASELINE, min, max);
    }

    /**
     * The multiplier for any other mob from vanilla stats: health-weighted,
     * attack-assisted, both against the x1.0 references (20 health, 2
     * attack - a plain zombie).
     *
     * @param maxHealth the mob's current max health (> 0)
     * @param attack    the mob's attack damage (>= 0)
     * @param min       the configured floor
     * @param max       the configured ceiling
     * @return the weighted ratio, clamped into [min, max]
     */
    public static double fromVanillaStats(double maxHealth, double attack,
            double min, double max) {
        double health = Math.max(0.0D, maxHealth) / BASELINE_HEALTH;
        double damage = Math.max(0.0D, attack) / BASELINE_ATTACK;
        return clamp(HEALTH_WEIGHT * health + ATTACK_WEIGHT * damage, min, max);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
