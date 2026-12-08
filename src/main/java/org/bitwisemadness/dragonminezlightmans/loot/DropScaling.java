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
 * <p>The battle-power driver is logarithmic (user ruling): the pack runs
 * lore-accurate power with transformation multipliers, so a linear
 * power/100 curve would pin the cap the moment a mob transforms. Instead
 * the curve is x1.0 at the 100 peak-human baseline and gains one step
 * per decade beyond it - a Super Saiyan's x50 reads as roughly +1.7
 * steps, and lore-scale millions stay inside the clamp band instead of
 * collapsing every strong mob onto the ceiling. The embedded datapack
 * (issue #35, {@link DropScalingTuning}) tunes the baseline, the steps
 * per decade and the band for the pack's own power numbers - the band
 * always bounded by the config clamps.</p>
 */
public final class DropScaling {

    /** Battle power that maps to x1.0 - the series' peak-human scale. */
    public static final double BATTLE_POWER_BASELINE = 100.0;

    /** Curve steps per decade of power - today's one (issue #35). */
    public static final double DEFAULT_STEP_PER_DECADE = 1.0;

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
     * The multiplier for a DMZ-managed mob from its battle power: x1.0 at
     * the peak-human baseline, one step per tenfold beyond it, clamped -
     * the issue #17 curve with the formula defaults, which is exactly
     * what runs when no datapack supplies tuning.
     *
     * @param battlePower the mob's calculated battle power (&gt;= 0)
     * @param min         the configured floor
     * @param max         the configured ceiling
     * @return 1 + log10(power / 100), clamped into [min, max]
     */
    public static double fromBattlePower(long battlePower, double min, double max) {
        return fromBattlePower(battlePower, BATTLE_POWER_BASELINE,
                DEFAULT_STEP_PER_DECADE, min, max);
    }

    /**
     * The same curve with the datapack's tuning (issue #35): the baseline
     * the x1.0 point sits on and the steps gained per decade, both
     * guarded - a non-positive or non-finite knob falls back to the
     * default rather than dividing by zero - then clamped into [min, max]
     * (the config clamps, which bound any datapack band).
     *
     * @param battlePower   the mob's calculated battle power (&gt;= 0)
     * @param baseline      power that maps to x1.0 (&gt; 0, else 100)
     * @param stepPerDecade curve steps per tenfold of power (&gt; 0, else 1)
     * @param min           the effective floor
     * @param max           the effective ceiling
     * @return 1 + step * log10(power / baseline), clamped into [min, max]
     */
    public static double fromBattlePower(long battlePower, double baseline,
            double stepPerDecade, double min, double max) {
        double power = Math.max(0.0D, battlePower);
        double base = baseline > 0.0D && Double.isFinite(baseline)
                ? baseline : BATTLE_POWER_BASELINE;
        double step = stepPerDecade > 0.0D && Double.isFinite(stepPerDecade)
                ? stepPerDecade : DEFAULT_STEP_PER_DECADE;
        return clamp(1.0D + step * Math.log10(power / base), min, max);
    }

    /**
     * The multiplier for any other mob from vanilla stats: health-weighted,
     * attack-assisted, both against the x1.0 references (20 health, 2
     * attack - a plain zombie).
     *
     * @param maxHealth the mob's current max health (&gt; 0)
     * @param attack    the mob's attack damage (&gt;= 0)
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
