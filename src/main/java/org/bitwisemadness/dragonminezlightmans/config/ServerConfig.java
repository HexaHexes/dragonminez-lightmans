package org.bitwisemadness.dragonminezlightmans.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The mod's SERVER configuration - issue #1 lands the first two keys of the
 * shared {@code dragonminez_lightmans-server.toml}: the currency toggles that
 * decide whether the pack's custom ladders are ever emitted. Issue #2
 * ({@code zeniNaming}) and issue #3 ({@code humanoidDropsOnly}) add their
 * keys to the same spec.
 *
 * <p>Both toggles are server policy, not client preference and not a
 * per-world datapack: a disabled currency makes every trade and drop that
 * would have paid in it pay in Zeni instead (same material, same counts) -
 * the chains themselves stay registered either way, so held coins remain
 * depositable money (ruling in issue #1).</p>
 *
 * <p>Values are read live through {@link ForgeConfigSpec.ConfigValue#get()}
 * at each conversion, so a config reload applies to the next trade built.
 * Conversion only ever runs with a server world loaded, where the spec is
 * always present.</p>
 */
public final class ServerConfig {

    /** Server key: whether Dokuro is ever emitted (default on). */
    public static final String DOKURO_ENABLED_KEY = "dokuroEnabled";

    /** Server key: whether Pol is ever emitted (default on). */
    public static final String POL_ENABLED_KEY = "polEnabled";

    /** Server key: whether LC's money reads as Zeni (default on). */
    public static final String ZENI_NAMING_KEY = "zeniNaming";

    /** Server key: whether only humanoid monsters drop coins (default on). */
    public static final String HUMANOID_DROPS_ONLY_KEY = "humanoidDropsOnly";

    private static final ForgeConfigSpec.Builder SERVER = new ForgeConfigSpec.Builder();

    /** Whether trades and drops may pay in the Dokuro ladder. */
    public static final ForgeConfigSpec.BooleanValue DOKURO_ENABLED =
            SERVER.comment("Pay trades and drop coins in Dokuro (the Namek, New Namek and "
                            + "Demon Realm currency). Off = those emissions fall back to Zeni "
                            + "- same material, same counts; the chain itself stays "
                            + "registered, so held Dokuro remains depositable money.")
                    .define(DOKURO_ENABLED_KEY, true);

    /** Whether trades and drops may pay in the Pol ladder. */
    public static final ForgeConfigSpec.BooleanValue POL_ENABLED =
            SERVER.comment("Pay trades and drop coins in Pol (the Frieza Army worlds' "
                            + "currency: Vegeta, New Vegeta, Frost Origin, Space, Ship "
                            + "Interiors). Off = those emissions fall back to Zeni - same "
                            + "material, same counts; the chain itself stays registered, so "
                            + "held Pol remains depositable money.")
                    .define(POL_ENABLED_KEY, true);

    /** Whether money totals and coin names read as Zeni (default on). */
    public static final ForgeConfigSpec.BooleanValue ZENI_NAMING =
            SERVER.comment("Show Lightman's Currency money totals with the pack's currency "
                            + "names after the amount (24,000,000 Zeni, 1,250 Chocolate, "
                            + "300 Antique, 300 Dokuro, 45,000 Pol, 24,000,000 Emeralds) "
                            + "and name the coin items after the pack's currencies (Copper "
                            + "Zeni, Antique Copper Zeni, ...). Off = Lightman's Currency's "
                            + "stock display and stock coin names, byte for byte.")
                    .define(ZENI_NAMING_KEY, true);

    /** Whether coin drops are filtered to humanoid monsters (default on). */
    public static final ForgeConfigSpec.BooleanValue HUMANOID_DROPS_ONLY =
            SERVER.comment("Only humanoid monsters drop coins: entity types in the "
                            + "#dragonminez_lightmans:coin_drop_humanoids tag pay, and "
                            + "every other mob on Lightman's Currency's droplist stops "
                            + "paying. Off = Lightman's stock droplist with no filter - "
                            + "the region and Frieza coin rules still apply.")
                    .define(HUMANOID_DROPS_ONLY_KEY, true);

    /** This mod's SERVER spec - registered as {@code dragonminez_lightmans-server.toml}. */
    public static final ForgeConfigSpec SPEC = SERVER.build();

    private ServerConfig() {
    }

    /** Whether Dokuro emissions are allowed right now (live read, default on). */
    public static boolean dokuroEnabled() {
        return DOKURO_ENABLED.get();
    }

    /** Whether Pol emissions are allowed right now (live read, default on). */
    public static boolean polEnabled() {
        return POL_ENABLED.get();
    }

    /** Whether money reads as Zeni right now (live read, default on). */
    public static boolean zeniNaming() {
        return ZENI_NAMING.get();
    }

    /** Whether only humanoid monsters drop coins right now (live read, default on). */
    public static boolean humanoidDropsOnly() {
        return HUMANOID_DROPS_ONLY.get();
    }
}
