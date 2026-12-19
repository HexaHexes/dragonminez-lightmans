package org.bitwisemadness.dragonminezlightmans.mixin;

import java.util.Set;

/**
 * The import-payment ownership decision (owner ruling 2026-12-19, the
 * pack crash of the same date): CULTIVATION owns the technique-import
 * payment surface, so this mod's import mixin yields while
 * dragonminez_cultivation ships.
 *
 * <p>Both mods redirect the same two call sites in
 * {@code ImportTechniqueC2S.lambda$handle$0} -
 * {@code Resources.getTrainingPointsExact()} and
 * {@code removeTrainingPoints(F)} - and mixin allows only one owner
 * per site: whichever config applies second failed its
 * {@code require = 1} with an {@code InjectionError} that aborted the
 * pack boot (order-dependent; the DBA pack hit it on 2026-12-19 after
 * jar swaps reshuffled the config order). Cultivation's
 * {@code ImportTechniqueCultivationMixin} (its A77 meridian pricing)
 * takes the surface; this mod's
 * {@code ImportTechniquePaymentMixin} applies only while cultivation
 * is absent. The OTHER dual-owned sites (UpdateSkillC2S,
 * CreateTechniqueC2S, the master shop) keep the issue #67 division -
 * cultivation yields those to this mod.</p>
 *
 * <p>This class holds the probe and the decision with no mixin or
 * Minecraft imports so the unit suite can grade them on a plain JVM;
 * {@code CultivationImportYieldPlugin} wires it into
 * {@code dragonminez_lightmans.mixins.json} (the class-presence probe
 * pattern - mixin configs prepare before {@code ModList} is
 * guaranteed, so class presence is the actual load-safety
 * condition).</p>
 */
public final class CultivationImportYield {

    /** The cultivation entry class probed at config load. */
    static final String CULTIVATION_MAIN =
            "org.bitwisemadness.dragonminezcultivation."
                    + "DragonMineZCultivation";

    /**
     * The mixins this mod withholds while cultivation ships. Only the
     * import payment mixin - the one dual-owned site the owner flipped
     * to cultivation (A114 canon).
     */
    static final Set<String> YIELDED = Set.of(
            "org.bitwisemadness.dragonminezlightmans.mixin."
                    + "ImportTechniquePaymentMixin");

    private CultivationImportYield() {
    }

    /**
     * Class-presence probe ({@code initialize=false} keeps it inert -
     * no {@code <clinit>} runs), fixed once at config load.
     *
     * @param loader the loader to probe on (the plugin's own)
     * @param className the entry class to look for
     * @return true when the class is on the classpath
     */
    static boolean classPresent(ClassLoader loader, String className) {
        try {
            Class.forName(className, false, loader);
            return true;
        } catch (ClassNotFoundException | LinkageError ex) {
            return false;
        }
    }

    /**
     * The {@code shouldApplyMixin} decision.
     *
     * @param cultivationPresent the probe result
     * @param mixinClassName the mixin being prepared
     * @return true when the mixin applies in this pack
     */
    static boolean applies(boolean cultivationPresent,
                           String mixinClassName) {
        return !cultivationPresent || !YIELDED.contains(mixinClassName);
    }
}
