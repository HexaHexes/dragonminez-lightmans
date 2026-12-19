package org.bitwisemadness.dragonminezlightmans.mixin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The import-payment ownership gate (owner ruling 2026-12-19): while
 * dragonminez_cultivation ships, {@code ImportTechniquePaymentMixin}
 * withholds - cultivation's A77 meridian pricing owns the surface -
 * and every other mixin applies exactly as before. Graded on a plain
 * JVM: the decision class holds no mixin or Minecraft imports.
 */
class CultivationImportYieldTest {

    private static final String IMPORT_MIXIN =
            "org.bitwisemadness.dragonminezlightmans.mixin."
                    + "ImportTechniquePaymentMixin";
    private static final String OTHER_MIXIN =
            "org.bitwisemadness.dragonminezlightmans.mixin."
                    + "ZeniSkillPaymentMixin";

    @Test
    void importMixinAppliesWhenCultivationAbsent() {
        assertTrue(CultivationImportYield.applies(false, IMPORT_MIXIN),
                "without cultivation the import mixin owns the surface");
    }

    @Test
    void importMixinYieldsWhenCultivationPresent() {
        assertFalse(CultivationImportYield.applies(true, IMPORT_MIXIN),
                "cultivation owns import payment while it ships");
    }

    @Test
    void otherMixinsNeverYield() {
        assertTrue(CultivationImportYield.applies(true, OTHER_MIXIN),
                "the issue #67 surfaces keep this mod's ownership");
        assertTrue(CultivationImportYield.applies(false, OTHER_MIXIN),
                "absent cultivation changes nothing else");
    }

    @Test
    void probeFindsPresentClassesAndMissesAbsentOnes() {
        assertTrue(CultivationImportYield.classPresent(
                        CultivationImportYieldTest.class.getClassLoader(),
                        "org.bitwisemadness.dragonminezlightmans."
                                + "DragonMineZLightmans"),
                "the repo's own entry class is on the test classpath");
        assertFalse(CultivationImportYield.classPresent(
                        CultivationImportYieldTest.class.getClassLoader(),
                        "org.bitwisemadness.dragonminezlightmans.NoSuchClass"),
                "an absent class probes false");
    }
}
