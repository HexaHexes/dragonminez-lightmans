package org.bitwisemadness.dragonminezlightmans.config;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import org.bitwisemadness.dragonminezlightmans.payment.ZeniPayment;

/**
 * The mod's SERVER configuration - issue #1 lands the first two keys of the
 * shared {@code dragonminez_lightmans-server.toml}: the currency toggles that
 * decide whether the pack's custom ladders are ever emitted. Issues #2, #3,
 * #16 and #19 add their keys to the same spec - never a second file.
 *
 * <p>Issue #16 splits the display flag into one naming switch per renamed
 * chain and completes the payment side with one emission switch per chain,
 * so every currency the pack touches has its own pair. The ruling holds for
 * all of them: a toggle only ever disables <em>this mod's own</em> behaviour
 * - off means stock Lightman's/vanilla, never a change inside Lightman's
 * systems - and the chains themselves stay registered either way, so held
 * coins remain depositable money (ruling in issue #1).</p>
 *
 * <p>Values are read live through {@link ForgeConfigSpec.ConfigValue#get()}
 * at each conversion, so a config reload applies to the next trade built.
 * Conversion only ever runs with a server world loaded, where the spec is
 * always present.</p>
 */
public final class ServerConfig {

    /** Server key: whether the pack's coin conversion runs at all (default on). */
    public static final String ZENI_ENABLED_KEY = "zeniEnabled";

    /** Server key: whether Dokuro is ever emitted (default on). */
    public static final String DOKURO_ENABLED_KEY = "dokuroEnabled";

    /** Server key: whether Pol is ever emitted (default on). */
    public static final String POL_ENABLED_KEY = "polEnabled";

    /** Server key: whether disabled side chains re-ladder in drops (default on = they stay stock). */
    public static final String CHOCOLATE_ENABLED_KEY = "chocolateEnabled";

    /** Server key: whether antique coins stay stock in drops (default on). */
    public static final String ANTIQUE_ENABLED_KEY = "antiqueEnabled";

    /** Server key: whether emeralds stay stock in drops (default on). */
    public static final String EMERALDS_ENABLED_KEY = "emeraldsEnabled";

    /** Server key: whether the Zeni chain reads as Zeni (default on). */
    public static final String ZENI_NAMING_KEY = "zeniNaming";

    /** Server key: whether the Dokuro chain reads as Dokuro (default on). */
    public static final String DOKURO_NAMING_KEY = "dokuroNaming";

    /** Server key: whether the Pol chain reads as Pol (default on). */
    public static final String POL_NAMING_KEY = "polNaming";

    /** Server key: whether only humanoid monsters drop coins (default on). */
    public static final String HUMANOID_DROPS_ONLY_KEY = "humanoidDropsOnly";

    /** Server key: whether drops scale with mob stats (default on). */
    public static final String DROP_STAT_SCALING_KEY = "dropStatScaling";

    /** Server key: the scaling multiplier floor (default 0.25). */
    public static final String DROP_SCALING_MIN_KEY = "dropScalingMin";

    /** Server key: the scaling multiplier ceiling (default 6.0). */
    public static final String DROP_SCALING_MAX_KEY = "dropScalingMax";

    /** Server key: per-tournament purses as {@code id=amount} entries. */
    public static final String TOURNAMENT_PURSES_KEY = "tournamentPurses";

    /** Server key: purse per difficulty star for tournaments without an entry (default 1,000,000). */
    public static final String TOURNAMENT_PURSE_PER_STAR_KEY = "tournamentPursePerStar";

    /** Server key: whether this mod appends its money wishes to the dragon wish lists (default on). */
    public static final String MONEY_WISHES_ENABLED_KEY = "moneyWishesEnabled";

    /** Server key: drops pay this mod's Zeni instead of Lightman's coins (default on, issue #39). */
    public static final String ZENI_DROPS_KEY = "zeniDrops";

    /** Server key: trades pay this mod's Zeni instead of Lightman's coins or emeralds (default on, issue #39). */
    public static final String ZENI_TRADES_KEY = "zeniTrades";

    /** Server key: chocolate coins never drop (default off, issue #39 workstream 3b). */
    public static final String SUPPRESS_CHOCOLATE_DROPS_KEY = "suppressChocolateDrops";

    /** Server key: ancient coins never drop (default off, issue #39 workstream 3b). */
    public static final String SUPPRESS_ANTIQUE_DROPS_KEY = "suppressAntiqueDrops";

    /** Server key: legacy Lightman coins convert to this mod's Zeni (default on, issue #39 workstream 6). */
    public static final String MIGRATE_LEGACY_COINS_KEY = "migrateLegacyCoins";

    /** Server key: Lightman's built-in chains leave the money surfaces (default on, issue #40). */
    public static final String HIDE_BUILTIN_CHAINS_KEY = "hideBuiltinChains";

    /** Server key: how often the Lightman's config patch runs (default always, issue #47). */
    public static final String LIGHTMANS_PATCH_KEY = "lightmansConfigPatch";

    /** Server key: what skill/form/technique acquisition costs (default zeni, issue #80). */
    public static final String SKILL_PAYMENT_MODE_KEY = "skillPaymentMode";

    /** Server key: Zeni charged per TP of price (default 10, issue #80). */
    public static final String ZENI_PER_TP_KEY = "zeniPerTp";

    private static final ForgeConfigSpec.Builder SERVER = new ForgeConfigSpec.Builder();

    // --- payment: which emissions this mod performs at all ---------------

    /**
     * The master switch on this mod's coin conversion (issue #16): with it
     * off the trade bridge never converts emeralds to coins and the drop
     * rewrite never re-denominates - DMZ, Sparking and vanilla trades keep
     * their vanilla emeralds, drops pass through exactly as Lightman rolled
     * them. Lightman's own systems are untouched either way.
     */
    public static final ForgeConfigSpec.BooleanValue ZENI_ENABLED =
            SERVER.comment("The pack's coin conversion: trades convert emeralds to "
                            + "ladder coins and drop coins re-denominate into the region's "
                            + "ladder. Off = the bridge stands down entirely - trades keep "
                            + "their vanilla emeralds and drops pass through as Lightman "
                            + "rolled them. Lightman's own behaviour is never changed.")
                    .define(ZENI_ENABLED_KEY, true);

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

    // --- own Zeni emission (issue #39) ------------------------------------

    /**
     * Whether drops pay this mod's Zeni chain (issue #39): on, every coin
     * our side of the drop funnel resolves through this mod's {@code zeni}
     * chain - Lightman's config tier items are patched to our coins and the
     * funnel re-denominates from there - and Lightman's regular coins stop
     * dropping. Off, Lightman's own ladder pays exactly as it does stock.
     * The owner's ruling: default on.
     */
    public static final ForgeConfigSpec.BooleanValue ZENI_DROPS =
            SERVER.comment("Pay drops in this mod's Zeni chain instead of "
                            + "Lightman's standard coins (Lightman's loot tier "
                            + "items are patched to the pack's coins to match). "
                            + "Off = Lightman's stock coins drop exactly as they "
                            + "do without this mod.")
                    .define(ZENI_DROPS_KEY, true);

    /**
     * Whether trades pay this mod's Zeni chain (issue #39): on, every
     * trade this bridge converts resolves Zeni outcomes through this mod's
     * {@code zeni} chain, and Lightman's own vanilla-trader conversion is
     * stood down so this bridge's yen-priced pass owns it. Off, trades pay
     * Lightman's coins or raw emeralds exactly as they do stock. The
     * owner's ruling: default on.
     */
    public static final ForgeConfigSpec.BooleanValue ZENI_TRADES =
            SERVER.comment("Pay trades in this mod's Zeni chain instead of "
                            + "Lightman's standard coins or raw emeralds. Off = "
                            + "trades convert exactly as they do without this "
                            + "mod.")
                    .define(ZENI_TRADES_KEY, true);

    // --- side-chain drop suppression (issue #39, workstream 3b) -----------

    /**
     * Whether chocolate coins are kept out of drops (issue #39, re-ruled
     * in #51): on, the funnel drops no chocolate stack and Lightman's
     * event loot replacement is stood down in his config, so the seasonal
     * events stop paying chocolate into entity and chest loot. Off,
     * Lightman's stock behaviour stands - the family rule: off is always
     * stock Lightman's. Owner ruling (issue #51): default on - the pack
     * ships with chocolate out of the drops.
     */
    public static final ForgeConfigSpec.BooleanValue SUPPRESS_CHOCOLATE_DROPS =
            SERVER.comment("Keep chocolate coins out of drops: this mod's "
                            + "funnel drops none, and Lightman's event loot "
                            + "replacement is disabled in his config. Off = "
                            + "Lightman's seasonal chocolate behaviour is stock.")
                    .define(SUPPRESS_CHOCOLATE_DROPS_KEY, true);

    /**
     * Whether ancient coins are kept out of drops (issue #39, workstream
     * 3b): on, the funnel drops no antique stack. Lightman's config
     * carries no antique drop key - a pack-wide scan found antique in no
     * loot table at all (its sources are seasonal rewards) - so the
     * funnel is the whole surface. Owner ruling: default off.
     */
    public static final ForgeConfigSpec.BooleanValue SUPPRESS_ANTIQUE_DROPS =
            SERVER.comment("Keep ancient coins out of drops: this mod's "
                            + "funnel drops none. Off = Lightman's stock "
                            + "behaviour.")
                    .define(SUPPRESS_ANTIQUE_DROPS_KEY, false);

    /**
     * Whether legacy Lightman coins convert to this mod's Zeni (issue #39,
     * workstream 6): on, the standard-chain coins in a joining player's
     * inventory and in any container they open become this mod's
     * {@code zeni_*} coins tier for tier - worth-preserving, naturally
     * idempotent (converted stacks are already Zeni). Chocolate and
     * antique coins are never touched: they belong to the suppression
     * path (the owner's ruling - only the normal coins migrate). The
     * owner's ruling: default on.
     */
    public static final ForgeConfigSpec.BooleanValue MIGRATE_LEGACY_COINS =
            SERVER.comment("Convert Lightman's standard coins to this mod's "
                            + "Zeni coins - tier for tier, worth preserved - "
                            + "in joining players' inventories and in "
                            + "containers they open. Off = legacy coins stay "
                            + "exactly as they are.")
                    .define(MIGRATE_LEGACY_COINS_KEY, true);

    /**
     * Whether Lightman's built-in chains leave the money surfaces (issue
     * #40): on, the ATM exchange pages hide main and chocolate so this
     * mod's Zeni stands as the default currency (with Dokuro and Pol
     * beside it), while the bank tabs and the wallet's money validity are
     * untouched - money already held can always come back out. Off, the
     * surfaces list every chain exactly as Lightman ships them. Owner
     * ruling: default on.
     */
    public static final ForgeConfigSpec.BooleanValue HIDE_BUILTIN_CHAINS =
            SERVER.comment("Hide Lightman's main and chocolate chains from "
                            + "the ATM exchange pages so this mod's Zeni is "
                            + "the default currency there. Off = the "
                            + "surfaces list every chain as stock.")
                    .define(HIDE_BUILTIN_CHAINS_KEY, true);

    /**
     * Side-chain emission switches (issue #16): on, Lightman's own coins
     * behave stock (chocolate event coins stay chocolate, antiques stay
     * antique, emeralds stay emeralds); off, this mod re-denominates coins
     * of that chain out of the drop funnel into the kill's regional ladder,
     * worth preserved - so a disabled chain cannot circulate, without ever
     * touching Lightman's own sources.
     */
    public static final ForgeConfigSpec.BooleanValue CHOCOLATE_ENABLED =
            SERVER.comment("Chocolate coins keep Lightman's stock behaviour in drops "
                            + "(the seasonal event pays chocolate). Off = coins of that "
                            + "chain falling out of a kill re-denominate into the region's "
                            + "ladder, worth preserved.")
                    .define(CHOCOLATE_ENABLED_KEY, true);

    /** Whether antique coins stay stock in drops. */
    public static final ForgeConfigSpec.BooleanValue ANTIQUE_ENABLED =
            SERVER.comment("Antique coins keep Lightman's stock behaviour in drops. Off = "
                            + "antique coins falling out of a kill re-denominate into the "
                            + "region's ladder, worth preserved.")
                    .define(ANTIQUE_ENABLED_KEY, true);

    /** Whether raw emeralds stay stock in drops. */
    public static final ForgeConfigSpec.BooleanValue EMERALDS_ENABLED =
            SERVER.comment("Raw emeralds falling out of a kill keep Lightman's stock "
                            + "behaviour (the emeralds chain). Off = they re-denominate "
                            + "into the region's ladder, worth preserved.")
                    .define(EMERALDS_ENABLED_KEY, true);

    // --- display: one naming switch per renamed chain --------------------

    /** Whether this mod's Zeni chain's totals read as Zeni (default on). */
    public static final ForgeConfigSpec.BooleanValue ZENI_NAMING =
            SERVER.comment("Show this mod's Zeni chain's totals with the pack's "
                            + "name after the amount (24,000,000 Zeni). Off = stock "
                            + "Lightman's display for this chain only; Zeni coins "
                            + "keep their own lang names either way. Lightman's own "
                            + "coins, blocks and piles are never renamed (issue #55).")
                    .define(ZENI_NAMING_KEY, true);

    /** Whether the Dokuro chain's totals read as Dokuro (default on). */
    public static final ForgeConfigSpec.BooleanValue DOKURO_NAMING =
            SERVER.comment("Show Dokuro totals as 300 Dokuro. Off = stock Lightman's "
                            + "display for this chain only; Dokuro coins keep their own "
                            + "lang names either way.")
                    .define(DOKURO_NAMING_KEY, true);

    /** Whether the Pol chain's totals read as Pol (default on). */
    public static final ForgeConfigSpec.BooleanValue POL_NAMING =
            SERVER.comment("Show Pol totals as 45,000 Pol. Off = stock Lightman's display "
                            + "for this chain only; Pol coins keep their own lang names "
                            + "either way.")
                    .define(POL_NAMING_KEY, true);

    // --- the roster gate (issue #3) --------------------------------------

    /** Whether coin drops are filtered to humanoid monsters (default on). */
    public static final ForgeConfigSpec.BooleanValue HUMANOID_DROPS_ONLY =
            SERVER.comment("Only humanoid monsters drop coins: entity types in the "
                            + "#dragonminez_lightmans:coin_drop_humanoids tag pay, and "
                            + "every other mob on Lightman's Currency's droplist stops "
                            + "paying. Off = Lightman's stock droplist with no filter - the "
                            + "region and Frieza coin rules still apply.")
                    .define(HUMANOID_DROPS_ONLY_KEY, true);

    /** Whether drops scale with mob stats (default on). */
    public static final ForgeConfigSpec.BooleanValue DROP_STAT_SCALING =
            SERVER.comment("Scale a kill's coin drops with the dying mob's power: "
                            + "DragonMineZ battle power for mobs its systems manage, "
                            + "vanilla health and attack otherwise - a 100-power or "
                            + "20-health mob drops exactly what it rolls, stronger mobs "
                            + "more, weaker less. Off = Lightman's stock roll, untouched.")
                    .define(DROP_STAT_SCALING_KEY, true);

    /** The scaling multiplier floor (default 0.25). */
    public static final ForgeConfigSpec.DoubleValue DROP_SCALING_MIN =
            SERVER.comment("The lowest multiplier a stat-scaled drop can reach - a "
                            + "weakling never drops less than this fraction of its roll. "
                            + "Hard clamp: a datapack's drop_scaling band never falls "
                            + "below it.")
                    .defineInRange(DROP_SCALING_MIN_KEY, 0.25D, 0.0D, 1.0D);

    /** The scaling multiplier ceiling (default 6.0). */
    public static final ForgeConfigSpec.DoubleValue DROP_SCALING_MAX =
            SERVER.comment("The highest multiplier a stat-scaled drop can reach - an "
                            + "elite never drops more than this multiple of its roll. "
                            + "Hard clamp: a datapack's drop_scaling band never exceeds "
                            + "it (default 6.0).")
                    .defineInRange(DROP_SCALING_MAX_KEY, 6.0D, 1.0D, 64.0D);

    /** Per-tournament purses - the champion's payout, paid in the venue's currency. */
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> TOURNAMENT_PURSES =
            SERVER.comment("Tournament purses as 'id=amount' entries: the zeni amount a "
                            + "champion wins (issue #18), paid in the venue dimension's "
                            + "currency. A tournament id without an entry falls back to "
                            + "its difficulty stars x tournamentPursePerStar.")
                    .defineList(TOURNAMENT_PURSES_KEY,
                            () -> List.of("baba=1000000", "budokai=10000000",
                                    "cell=5000000", "otherworld=25000000",
                                    "TENKAICHI=10000000", "TOURNAMENT_OF_POWER=10000000"),
                            entry -> entry instanceof String text && text.contains("="));

    /** Purse per star for unknown tournaments (default 1,000,000). */
    public static final ForgeConfigSpec.LongValue TOURNAMENT_PURSE_PER_STAR =
            SERVER.comment("The purse for a tournament with no explicit entry, per "
                            + "difficulty star: a 1-star tournament pays this much, a "
                            + "5-star tournament five times it.")
                    .defineInRange(TOURNAMENT_PURSE_PER_STAR_KEY, 1_000_000L, 0L,
                            Long.MAX_VALUE);

    // --- wishes (issue #19) ----------------------------------------------

    /**
     * The money-wish merge (issue #19): with it on, every dragon's wish
     * list gains this mod's single currency wish - Zeni for Shenron,
     * Dokuro for Porunga and the Demon Realm's Porunga - granted as coin
     * stacks of that dimension's ladder. Off, DragonMine Z's lists load
     * exactly as its own configs and defaults define them: this toggle
     * only ever disables this mod's own addition.
     */
    public static final ForgeConfigSpec.BooleanValue MONEY_WISHES_ENABLED =
            SERVER.comment("Append this mod's money wishes to DragonMine Z's dragon "
                            + "wish lists (one currency wish per dragon, paid in that "
                            + "dimension's ladder). Off = DragonMine Z's wish lists "
                            + "load stock.")
                    .define(MONEY_WISHES_ENABLED_KEY, true);

    /**
     * How often the Lightman's config patch runs (issue #47): {@code always}
     * re-pins the loot tier items and folds this mod's drop roster into
     * Lightman's config on every server start, {@code once} runs the patch a
     * single time and then flips this key to {@code off}, and {@code off}
     * leaves Lightman's file untouched - stock Lightman's behaviour, exactly
     * as a world without this mod. Owner ruling: default always.
     */
    public static final ForgeConfigSpec.ConfigValue<String> LIGHTMANS_PATCH =
            SERVER.comment("How often the Lightman's config patch runs. \"always\" "
                            + "re-pins the loot tier items and merges this mod's drop "
                            + "roster on every server start (default), \"once\" runs "
                            + "it a single time then switches itself off, and \"off\" "
                            + "never touches Lightman's config file.")
                    .defineInList(LIGHTMANS_PATCH_KEY, LightmansConfigPatch.DEFAULT_MODE,
                            LightmansConfigPatch.PATCH_MODES);

    // --- skill/form/technique payment (issue #80) -------------------------

    /**
     * What DMZ's skill, form and technique acquisition costs (issue #80).
     * Owner rulings: Zeni is a global server mode - no per-player choice,
     * no client payment UI - default {@code zeni}, with {@code tp}
     * restoring DMZ's stock training-point behaviour for every purchase.
     * In zeni mode the stock TP price is charged as this mod's Zeni from
     * the buyer's wallet at {@link #ZENI_PER_TP} per TP; every stock gate
     * (form lock, nearby master, race allowlist, quest-locked rows) holds
     * in both modes and only the currency changes. The third value,
     * {@code material} (issue #82), charges cultivation's datapack price
     * rows for skills, prices forms at nothing, and spends realm progress
     * plus ki for technique creation - see {@code MaterialPayment}.
     */
    public static final ForgeConfigSpec.ConfigValue<String> SKILL_PAYMENT_MODE =
            SERVER.comment("What DragonMine Z's skill, form and technique "
                            + "acquisition costs: \"zeni\" charges this mod's Zeni "
                            + "from the buyer's wallet at zeniPerTp per TP of price "
                            + "(default), \"tp\" restores stock training points, "
                            + "\"material\" charges cultivation's datapack-priced "
                            + "items (forms free, creation costs realm progress + ki).")
                    .defineInList(SKILL_PAYMENT_MODE_KEY, ZeniPayment.MODE_ZENI,
                            ZeniPayment.MODES);

    /**
     * Zeni per TP of price (issue #80). Owner ruling: default 10, so
     * kiboost's 2,000-TP first rung costs 20,000 Zeni, gum_bind 90,000
     * and the 104,000-TP top superform 1,040,000 - measured against
     * tournament purses of 1M-25M.
     */
    public static final ForgeConfigSpec.IntValue ZENI_PER_TP =
            SERVER.comment("Zeni charged per training point of a stock TP "
                            + "price: a 2,000-TP skill costs 20,000 Zeni at the "
                            + "default 10, the 104,000-TP top form 1,040,000.")
                    .defineInRange(ZENI_PER_TP_KEY, 10, 1, 1_000_000);

    /** This mod's SERVER spec - registered as {@code dragonminez_lightmans-server.toml}. */
    public static final ForgeConfigSpec SPEC = SERVER.build();

    private ServerConfig() {
    }

    /** Whether the pack's coin conversion runs right now (live read, default on). */
    public static boolean zeniEnabled() {
        return ZENI_ENABLED.get();
    }

    /** Whether Dokuro emissions are allowed right now (live read, default on). */
    public static boolean dokuroEnabled() {
        return DOKURO_ENABLED.get();
    }

    /** Whether Pol emissions are allowed right now (live read, default on). */
    public static boolean polEnabled() {
        return POL_ENABLED.get();
    }

    /** Whether drops pay this mod's Zeni chain right now (live read, default on). */
    public static boolean zeniDrops() {
        return ZENI_DROPS.get();
    }

    /** Whether trades pay this mod's Zeni chain right now (live read, default on). */
    public static boolean zeniTrades() {
        return ZENI_TRADES.get();
    }

    /** Whether chocolate coins are kept out of drops right now (live read, default on, issue #51). */
    public static boolean suppressChocolateDrops() {
        return SUPPRESS_CHOCOLATE_DROPS.get();
    }

    /** Whether ancient coins are kept out of drops right now (live read, default off). */
    public static boolean suppressAntiqueDrops() {
        return SUPPRESS_ANTIQUE_DROPS.get();
    }

    /** Whether legacy Lightman coins convert to this mod's Zeni right now (live read, default on). */
    public static boolean migrateLegacyCoins() {
        return MIGRATE_LEGACY_COINS.get();
    }

    /** Whether Lightman's built-in chains are hidden from the money surfaces right now (live read, default on). */
    public static boolean hideBuiltinChains() {
        return HIDE_BUILTIN_CHAINS.get();
    }

    /** How often the Lightman's config patch runs right now (live read, default always, issue #47). */
    public static String lightmansPatch() {
        return LIGHTMANS_PATCH.get();
    }

    /** Whether chocolate coins stay stock in drops right now (live read, default on). */
    public static boolean chocolateEnabled() {
        return CHOCOLATE_ENABLED.get();
    }

    /** Whether antique coins stay stock in drops right now (live read, default on). */
    public static boolean antiqueEnabled() {
        return ANTIQUE_ENABLED.get();
    }

    /** Whether raw emeralds stay stock in drops right now (live read, default on). */
    public static boolean emeraldsEnabled() {
        return EMERALDS_ENABLED.get();
    }

    /** Whether this mod's Zeni chain reads as Zeni right now (live read, default on). */
    public static boolean zeniNaming() {
        return ZENI_NAMING.get();
    }

    /** Whether the Dokuro chain reads as Dokuro right now (live read, default on). */
    public static boolean dokuroNaming() {
        return DOKURO_NAMING.get();
    }

    /** Whether the Pol chain reads as Pol right now (live read, default on). */
    public static boolean polNaming() {
        return POL_NAMING.get();
    }

    /** Whether only humanoid monsters drop coins right now (live read, default on). */
    public static boolean humanoidDropsOnly() {
        return HUMANOID_DROPS_ONLY.get();
    }

    /** Whether drops scale with mob stats right now (live read, default on). */
    public static boolean dropStatScaling() {
        return DROP_STAT_SCALING.get();
    }

    /** The scaling multiplier floor right now (live read, default 0.25). */
    public static double dropScalingMin() {
        return DROP_SCALING_MIN.get();
    }

    /** The scaling multiplier ceiling right now (live read, default 6.0). */
    public static double dropScalingMax() {
        return DROP_SCALING_MAX.get();
    }

    /** The configured tournament purses right now (live read, {@code id=amount} entries). */
    public static List<? extends String> tournamentPurses() {
        return TOURNAMENT_PURSES.get();
    }

    /** The purse per difficulty star for unknown tournaments right now (live read, default 1,000,000). */
    public static long tournamentPursePerStar() {
        return TOURNAMENT_PURSE_PER_STAR.get();
    }

    /** Whether the money-wish merge runs right now (live read, default on). */
    public static boolean moneyWishesEnabled() {
        return MONEY_WISHES_ENABLED.get();
    }

    /** What skill/form/technique purchases cost right now (live read, default zeni, issue #80). */
    public static String skillPaymentMode() {
        return SKILL_PAYMENT_MODE.get();
    }

    /** The Zeni-per-TP rate right now (live read, default 10, issue #80). */
    public static int zeniPerTp() {
        return ZENI_PER_TP.get();
    }
}
