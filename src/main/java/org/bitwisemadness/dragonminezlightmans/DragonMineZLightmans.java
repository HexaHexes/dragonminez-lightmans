package org.bitwisemadness.dragonminezlightmans;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * DragonMine Z: Lightman's Currency Support - the mod entry point.
 *
 * <p>The mod bridges DragonMine Z and DMZ Sparking with Lightman's Currency,
 * gated behind the mandatory dependencies declared in {@code mods.toml}
 * (DragonMine Z, DMZ Sparking, Lightman's Currency - without them there is
 * nothing to bridge): trades that cost or pay emeralds cost and pay
 * Lightman's Currency coin items instead (issue #1), money displays as Zeni
 * totals behind a server config toggle (issue #2), and DragonMine Z and DMZ
 * Sparking hostile mobs drop Lightman's Currency coins (issue #3). This class
 * carries the identity constants every other class references; feature
 * wiring (event subscribers, mixins, config) lives in its own classes as
 * each feature lands.</p>
 */
@Mod(DragonMineZLightmans.MOD_ID)
public final class DragonMineZLightmans {

    public static final String MOD_ID = "dragonminez_lightmans";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DragonMineZLightmans() {
        LOGGER.info("DragonMine Z: Lightman's Currency Support initialized");
    }
}
