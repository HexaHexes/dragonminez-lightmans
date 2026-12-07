package org.bitwisemadness.dragonminezlightmans.display;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;

/**
 * The client-visible naming flags - one per renamed chain of this mod's
 * own (issues #2, #16 and #55). Display formatting runs wherever
 * Lightman's Currency renders - including the client, where the SERVER
 * config never loads - so the server's values are mirrored here twice:
 * config events update the flags on the side that owns the config, and
 * one login payload copies the whole set to the joining client
 * ({@code ZeniNamingChannel}).
 *
 * <p>All default to {@code true}, the shipped config defaults, so the
 * window between join and payload - and a gametest run with no player at
 * all - formats exactly like the server's stock settings. Issue #55
 * retired the Lightman-chain flags (chocolate, antique, emeralds) along
 * with the block-rename path they gated: this mod no longer renames
 * anything Lightman owns, so only this mod's three chains and the ATM
 * hide-builtin switch carry flags now. Unknown chain ids are treated as
 * enabled: this mod only ever formats chains it names, and a chain it
 * does not know is not one it renames.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ZeniNamingState {

    private static volatile boolean zeni = true;
    private static volatile boolean dokuro = true;
    private static volatile boolean pol = true;
    private static volatile boolean hideBuiltins = true;

    private ZeniNamingState() {
    }

    /**
     * Whether one chain's naming is on right now. Chain ids match
     * {@code MoneyDisplay.nameForChain} for this mod's own chains.
     *
     * @param chainId the chain to check ({@code zeni}, {@code dokuro},
     *                {@code pol})
     * @return true when this chain's totals render as the pack names
     */
    public static boolean enabledFor(String chainId) {
        if (chainId == null) {
            return true;
        }
        return switch (chainId) {
            case "zeni" -> zeni;
            case "dokuro" -> dokuro;
            case "pol" -> pol;
            default -> true;
        };
    }

    /**
     * Sets every chain flag at once - the all-on default, the config
     * mirror's granularity for tests, and the restore in gametest finally
     * blocks.
     *
     * @param value the value every flag takes
     */
    public static void setEnabled(boolean value) {
        zeni = value;
        dokuro = value;
        pol = value;
        hideBuiltins = value;
    }

    /**
     * Sets one chain's flag - the login payload handler and the per-chain
     * gametest cases call this.
     *
     * @param chainId the chain to set ({@code zeni}, {@code dokuro},
     *                {@code pol})
     * @param value   the chain's new flag
     */
    public static void setChain(String chainId, boolean value) {
        switch (chainId) {
            case "zeni" -> zeni = value;
            case "dokuro" -> dokuro = value;
            case "pol" -> pol = value;
            default -> {
                // Unknown chains have no flag to set.
            }
        }
    }

    /**
     * Whether Lightman's built-in chains are hidden from the money
     * surfaces (issue #40) - the ATM exchange pages exclude main and
     * chocolate so this mod's Zeni is the default currency there.
     *
     * @return true when the built-ins are hidden (default on)
     */
    public static boolean hideBuiltins() {
        return hideBuiltins;
    }

    /**
     * Packs the flags into the login payload's bitmask (issues #16, #40
     * and #55). The positions of the retired bits - 2 (chocolate),
     * 4 (antique) and 32 (emeralds) - stay unused rather than being
     * renumbered, so old and new builds read each other's payloads
     * without a protocol bump.
     *
     * @return the bitmask {@link ZeniNamingState#applyFlags(int)} decodes
     */
    public static int flags() {
        int flags = 0;
        if (zeni) {
            flags |= 1;
        }
        if (dokuro) {
            flags |= 8;
        }
        if (pol) {
            flags |= 16;
        }
        if (hideBuiltins) {
            flags |= 64;
        }
        return flags;
    }

    /**
     * Applies a login payload's bitmask - the mirror of {@link #flags()}.
     *
     * @param flags the chain flags at their historic bit positions
     */
    public static void applyFlags(int flags) {
        zeni = (flags & 1) != 0;
        dokuro = (flags & 8) != 0;
        pol = (flags & 16) != 0;
        hideBuiltins = (flags & 64) != 0;
    }

    /**
     * Mirrors the server config into the flags whenever it loads or
     * reloads (mod bus - only this mod's configs reach this subscriber).
     *
     * @param event the config load/reload signal
     */
    @SubscribeEvent
    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == ServerConfig.SPEC) {
            zeni = ServerConfig.zeniNaming();
            dokuro = ServerConfig.dokuroNaming();
            pol = ServerConfig.polNaming();
            hideBuiltins = ServerConfig.hideBuiltinChains();
        }
    }
}
