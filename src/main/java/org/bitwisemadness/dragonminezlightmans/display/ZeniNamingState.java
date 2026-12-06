package org.bitwisemadness.dragonminezlightmans.display;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;

/**
 * The client-visible naming flags - one per renamed chain (issues #2 and
 * #16). Display and rename formatting run wherever Lightman's Currency
 * renders - including the client, where the SERVER config never loads - so
 * the server's values are mirrored here twice: config events update the
 * flags on the side that owns the config, and one login payload copies the
 * whole set to the joining client ({@code ZeniNamingChannel}).
 *
 * <p>All six default to {@code true}, the shipped config defaults, so the
 * window between join and payload - and a gametest run with no player at
 * all - formats exactly like the server's stock settings. Unknown chain
 * ids are treated as enabled: this mod only ever formats chains it names,
 * and a chain it does not know is not one it renames.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ZeniNamingState {

    private static volatile boolean zeni = true;
    private static volatile boolean chocolate = true;
    private static volatile boolean antique = true;
    private static volatile boolean dokuro = true;
    private static volatile boolean pol = true;
    private static volatile boolean emeralds = true;
    private static volatile boolean hideBuiltins = true;

    private ZeniNamingState() {
    }

    /**
     * Whether one chain's naming is on right now. Chain ids match
     * {@code MoneyDisplay.nameForChain}, plus the {@code antique} sentinel
     * kept as a login-payload bit for Lightman's ancient money (which is
     * not a chain - issue #39 left it rendering stock).
     *
     * @param chainId the chain to check ({@code main}, {@code chocolate_coins},
     *                {@code dokuro}, {@code pol}, {@code emeralds}, {@code antique}
     *                - the latter two kept as sentinels for the login
     *                payload's bit layout even though issue #39 left those
     *                chains rendering stock)
     * @return true when this chain's totals and coin names render as the pack names
     */
    public static boolean enabledFor(String chainId) {
        if (chainId == null) {
            return true;
        }
        return switch (chainId) {
            case "main" -> zeni;
            case "zeni" -> zeni;
            case "chocolate_coins" -> chocolate;
            case "antique" -> antique;
            case "dokuro" -> dokuro;
            case "pol" -> pol;
            case "emeralds" -> emeralds;
            default -> true;
        };
    }

    /**
     * Sets every chain's flag at once - the all-on default, the config
     * mirror's granularity for tests, and the restore in gametest finally
     * blocks.
     *
     * @param value the value every chain flag takes
     */
    public static void setEnabled(boolean value) {
        zeni = value;
        chocolate = value;
        antique = value;
        dokuro = value;
        pol = value;
        emeralds = value;
        hideBuiltins = value;
    }

    /**
     * Sets one chain's flag - the login payload handler and the per-chain
     * gametest cases call this.
     *
     * @param chainId the chain to set ({@code main}, {@code chocolate_coins},
     *                {@code dokuro}, {@code pol}, {@code emeralds}, {@code antique})
     * @param value   the chain's new flag
     */
    public static void setChain(String chainId, boolean value) {
        switch (chainId) {
            case "main" -> zeni = value;
            case "zeni" -> zeni = value;
            case "chocolate_coins" -> chocolate = value;
            case "antique" -> antique = value;
            case "dokuro" -> dokuro = value;
            case "pol" -> pol = value;
            case "emeralds" -> emeralds = value;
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
     * Packs the flags into the login payload's bitmask (issues #16 and #40).
     *
     * @return the bitmask {@link ZeniNamingState#applyFlags(int)} decodes
     */
    public static int flags() {
        int flags = 0;
        if (zeni) {
            flags |= 1;
        }
        if (chocolate) {
            flags |= 2;
        }
        if (antique) {
            flags |= 4;
        }
        if (dokuro) {
            flags |= 8;
        }
        if (pol) {
            flags |= 16;
        }
        if (emeralds) {
            flags |= 32;
        }
        if (hideBuiltins) {
            flags |= 64;
        }
        return flags;
    }

    /**
     * Applies a login payload's bitmask - the mirror of {@link #flags()}.
     *
     * @param flags the six chain flags as bits 0..5
     */
    public static void applyFlags(int flags) {
        zeni = (flags & 1) != 0;
        chocolate = (flags & 2) != 0;
        antique = (flags & 4) != 0;
        dokuro = (flags & 8) != 0;
        pol = (flags & 16) != 0;
        emeralds = (flags & 32) != 0;
        hideBuiltins = (flags & 64) != 0;
    }

    /**
     * Mirrors the server config into the flags whenever it loads or reloads
     * (mod bus - only this mod's configs reach this subscriber).
     *
     * @param event the config load/reload signal
     */
    @SubscribeEvent
    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == ServerConfig.SPEC) {
            zeni = ServerConfig.zeniNaming();
            chocolate = ServerConfig.chocolateNaming();
            antique = ServerConfig.antiqueNaming();
            dokuro = ServerConfig.dokuroNaming();
            pol = ServerConfig.polNaming();
            emeralds = ServerConfig.emeraldsNaming();
            hideBuiltins = ServerConfig.hideBuiltinChains();
        }
    }
}
