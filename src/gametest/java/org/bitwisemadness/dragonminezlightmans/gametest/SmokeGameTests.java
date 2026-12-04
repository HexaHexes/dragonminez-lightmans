package org.bitwisemadness.dragonminezlightmans.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.fml.ModList;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * Smoke tests: prove the mod loads beside the exact mod graph the pack runs
 * (DragonMine Z with its mandatory geckolib/curios/terrablender dependencies,
 * DMZ Sparking and Lightman's Currency - staged into the run by
 * {@code gametestMods}) and the GameTest harness resolves the empty structure
 * template.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.gradle} in sync with
 * the number of {@code @GameTest} methods across this source set, or the
 * harness fails the run.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmokeGameTests {

    private SmokeGameTests() {
    }

    /** The mod is loaded and the empty structure template resolves. */
    @GameTest(template = "empty")
    public static void mod_loads(GameTestHelper helper) {
        helper.succeed();
    }

    /** DragonMine Z - the trade classes and hostile roster this mod bridges. */
    @GameTest(template = "empty")
    public static void dependency_dragonminez_loaded(GameTestHelper helper) {
        requireLoaded(helper, "dragonminez");
    }

    /** DMZ Sparking - the saga trades and boss roster. */
    @GameTest(template = "empty")
    public static void dependency_dmzsparking_loaded(GameTestHelper helper) {
        requireLoaded(helper, "dmzsparking");
    }

    /** Lightman's Currency - the coins trades pay in and mobs drop. */
    @GameTest(template = "empty")
    public static void dependency_lightmanscurrency_loaded(GameTestHelper helper) {
        requireLoaded(helper, "lightmanscurrency");
    }

    private static void requireLoaded(GameTestHelper helper, String modId) {
        if (!ModList.get().isLoaded(modId)) {
            helper.fail("required mod is not loaded: " + modId);
            return;
        }
        helper.succeed();
    }
}
