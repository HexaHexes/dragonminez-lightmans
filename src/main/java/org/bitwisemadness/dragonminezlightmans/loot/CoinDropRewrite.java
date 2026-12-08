package org.bitwisemadness.dragonminezlightmans.loot;

import com.dragonminez.common.init.entities.MobBattlePowerHelper;
import io.github.lightman314.lightmanscurrency.LCConfig;
import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.coin.CoinEntry;
import io.github.lightman314.lightmanscurrency.common.items.AncientCoinItem;
import io.github.lightman314.lightmanscurrency.common.loot.LootManager;
import io.github.lightman314.lightmanscurrency.common.loot.tiers.EntityPoolLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;
import org.bitwisemadness.dragonminezlightmans.economy.CoinMap;
import org.bitwisemadness.dragonminezlightmans.economy.CurrencyMatrix;
import org.bitwisemadness.dragonminezlightmans.economy.DropCurrency;

/**
 * The post-roll currency rewrite (issues #3, #16 and #17): the coin stacks
 * Lightman's loot rolled are re-denominated into the dying entity's ladder
 * - the region matrix, Frieza's army-wage override ahead of it, each share
 * through its own currency toggle - with the worth preserved exactly, and
 * since issue #17 scaled by the dying mob's power first (DragonMineZ
 * battle power for mobs its systems manage, vanilla health and attack
 * otherwise, clamped by config).
 *
 * <p>Eligibility is Lightman's own data plus issue #16's emission switches:
 * standard-chain core coins rewrite whenever the ladders are not pure Zeni
 * (re-denominating main into main is the identity - unless scaling moved
 * the worth), the disabled side chains - chocolate, emeralds, antique -
 * rewrite whenever their toggle is off, and everything else (enabled side
 * chains, other event chains, off-ladder stacks) passes through untouched.
 * With {@code zeniEnabled} off the whole bridge stands down and the
 * original list is returned. A kill whose roll changes nothing returns the
 * original list too, so a no-op transform never rebuilds anything, and a
 * stack scaled to zero drops nothing at all. {@link DropCapture} supplies
 * the entity - this runs inside {@code LootManager.DropEntityLoot}, below
 * the gate that recorded it.</p>
 *
 * <p>Since issue #47 the funnel also pays the kill's tier floor: a
 * qualifying roll that ends up holding no money at all still drops one
 * coin of the kill's own tier - Lightman's configured {@code lootItemT*}
 * item, denominated through the kill's ladders like any rolled stack,
 * with a stock-multiplier retry so scaling can never round the guarantee
 * away. Only while this mod's Zeni drops are on: stock stances keep
 * Lightman's chance behaviour, and a roll that already holds money is
 * never topped up.</p>
 *
 * <p>Since issues #56, #58 and #60 the funnel also warns on the four
 * states it cannot produce (or can only produce as a misconfiguration):
 * a rewrite that lost its captured entity, a bridge that stood down with
 * a roll waiting, a paid region whose ladders resolved to pure Zeni, and
 * an output that still holds standard coins although no ladder leg pays
 * them - one WARN each, decisions in {@link DropTrace}, no behaviour
 * change.</p>
 *
 * <p>Since issue #65 every invocation also logs one INFO line with the
 * entity, dimension, ladders and the roll's input and output - the
 * positive record whose absence on a coin-dropping kill proves the
 * handler never ran.</p>
 */
public final class CoinDropRewrite {

    /** The tier digits in Lightman's loot table paths ({@code .../tier2}). */
    private static final Pattern TIER_PATH = Pattern.compile("tier([1-6])");

    private CoinDropRewrite() {
    }

    /**
     * Drops the suppressed side chains from one roll (issue #39,
     * workstream 3b): with a suppression switch on, every chocolate stack
     * (or antique stack) leaves the list before any other rule runs - the
     * funnel is the whole mob-drop surface, since a pack-wide scan found
     * antique in no loot table and chocolate enters loot only through
     * Lightman's event replacement, which the config patch stands down.
     * Both switches off returns the original list untouched.
     *
     * @param drops     the rolls about to be rewritten
     * @param chocolate whether chocolate coins are suppressed
     * @param antique   whether ancient coins are suppressed
     * @return the filtered stacks, or the original list when unchanged
     */
    static List<ItemStack> suppress(List<ItemStack> drops, boolean chocolate,
            boolean antique) {
        if (!chocolate && !antique) {
            return drops;
        }
        List<ItemStack> result = null;
        for (int index = 0; index < drops.size(); index++) {
            ItemStack stack = drops.get(index);
            boolean gone = (chocolate && isChocolate(stack))
                    || (antique && isAntique(stack));
            if (gone) {
                if (result == null) {
                    result = new ArrayList<>(drops.subList(0, index));
                }
                continue;
            }
            if (result != null) {
                result.add(stack);
            }
        }
        return result != null ? result : drops;
    }

    /** Whether one stack is Lightman's chocolate coin of any tier. */
    private static boolean isChocolate(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("lightmanscurrency")
                && id.getPath().startsWith("coin_chocolate_");
    }

    /** Whether one stack is Lightman's ancient money. */
    private static boolean isAntique(ItemStack stack) {
        return stack.getItem() instanceof AncientCoinItem;
    }

    /**
     * Rewrites one death's rolled drops on the dying entity's dimension,
     * scaled by the entity's stats (issue #17) and floored at the tier
     * Lightman's pools would roll for it (issue #47).
     *
     * @param drops  the stacks Lightman is about to drop
     * @param entity the dying entity; null passes the drops through
     * @return the rewritten stacks, or the original list when unchanged
     */
    public static List<ItemStack> rewrite(List<ItemStack> drops, Entity entity) {
        if (entity == null) {
            if (DropTrace.traceLostCapture(drops.size())) {
                DragonMineZLightmans.LOGGER.warn(
                        "Drop funnel ran without its captured entity (issue #56): "
                                + "the roll cannot be re-denominated. roll=[{}]",
                        describe(drops));
            }
            return drops;
        }
        return rewrite(drops, entity.level().dimension().location().toString(),
                DropTags.isFrieza(entity), multiplierFor(entity),
                floorTierFor(entity), entity);
    }

    /**
     * Rewrites one death's rolled drops unscaled and unfloored - the
     * pre-#17 contract, for callers and tests that do not read stats.
     *
     * @param drops       the stacks Lightman is about to drop
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @return the rewritten stacks, or the original list when unchanged
     */
    public static List<ItemStack> rewrite(List<ItemStack> drops, String dimensionId,
            boolean frieza) {
        return rewrite(drops, dimensionId, frieza, 1.0D, 0);
    }

    /**
     * Rewrites one death's rolled drops for a dimension, Frieza status and
     * stat multiplier - the currency toggles are read live here, at the
     * moment of the kill. No tier floor: callers with no entity pass zero.
     *
     * @param drops       the stacks Lightman is about to drop
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @param multiplier  the stat scaling factor (issue #17); 1.0 is stock
     * @return the rewritten stacks, or the original list when unchanged
     */
    public static List<ItemStack> rewrite(List<ItemStack> drops, String dimensionId,
            boolean frieza, double multiplier) {
        return rewrite(drops, dimensionId, frieza, multiplier, 0);
    }

    /**
     * Rewrites one death's rolled drops and, when the roll came up empty,
     * pays the kill's tier floor (issue #47).
     *
     * @param drops       the stacks Lightman is about to drop
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @param multiplier  the stat scaling factor (issue #17); 1.0 is stock
     * @param floorTier   the kill's loot tier, 1-6; 0 pays no floor
     * @return the rewritten stacks, or the original list when unchanged
     */
    public static List<ItemStack> rewrite(List<ItemStack> drops, String dimensionId,
            boolean frieza, double multiplier, int floorTier) {
        return rewrite(drops, dimensionId, frieza, multiplier, floorTier, null);
    }

    /**
     * The same rewrite carrying the dying entity for the issue #56 trace -
     * {@code null} for the direct callers, which have no entity to name in
     * a warning. The trace runs only where nothing converted: a roll that
     * passed every stack through under ladders conversion was forced on.
     *
     * @param drops       the stacks Lightman is about to drop
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @param multiplier  the stat scaling factor (issue #17); 1.0 is stock
     * @param floorTier   the kill's loot tier, 1-6; 0 pays no floor
     * @param entity      the dying entity, or null when a caller has none
     * @return the rewritten stacks, or the original list when unchanged
     */
    private static List<ItemStack> rewrite(List<ItemStack> drops, String dimensionId,
            boolean frieza, double multiplier, int floorTier, Entity entity) {
        List<ItemStack> rolled = drops;
        drops = suppress(drops, ServerConfig.suppressChocolateDrops(),
                ServerConfig.suppressAntiqueDrops());
        DropCurrency.Ladders ladders = DropCurrency.laddersFor(dimensionId, frieza,
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled(),
                ServerConfig.zeniDrops());
        boolean zeniOnly = !ladders.isSplit()
                && (CurrencyMatrix.LC_MAIN_CHAIN.equals(ladders.first())
                        || CurrencyChainSpec.ZENI_CHAIN.equals(ladders.first()));
        if (!ServerConfig.zeniEnabled()) {
            // Issue #16: with the bridge off nothing re-denominates - and
            // issue #60 says so out loud when a roll was already waiting,
            // because every other probe sits behind this gate.
            if (DropTrace.traceBridgeDown(drops.size())) {
                warnKill("stood down with zeniEnabled=false", dimensionId,
                        frieza, ladders, zeniOnly, entity, drops);
            }
            logFunnel(dimensionId, frieza, ladders, entity, rolled, drops);
            return drops;
        }
        if (DropTrace.traceRegionFallback(CurrencyMatrix.isPaidRegion(dimensionId),
                zeniOnly)) {
            // Issue #58: a paid region resolved pure Zeni - impossible with
            // the toggles on, the documented fallback with them off; either
            // way the line carries the reads that say which.
            warnKill("resolved pure-Zeni ladders in a paid region",
                    dimensionId, frieza, ladders, zeniOnly, entity, drops);
        }
        if (zeniOnly && ServerConfig.chocolateEnabled() && ServerConfig.antiqueEnabled()
                && ServerConfig.emeraldsEnabled() && multiplier == 1.0D) {
            // Main into main is the identity (and scaling has not moved the
            // worth), every side chain is stock: nothing in this roll can
            // change, so the original list stands - bar the tier floor.
            List<ItemStack> out = withFloor(drops, floorTier, ladders, multiplier);
            logFunnel(dimensionId, frieza, ladders, entity, rolled, out);
            return out;
        }
        List<ItemStack> result = null;
        for (int index = 0; index < drops.size(); index++) {
            ItemStack stack = drops.get(index);
            List<CoinMap.Plan> plans = plansFor(stack, ladders, multiplier);
            if (plans == null) {
                if (result != null) {
                    result.add(stack);
                }
                continue;
            }
            if (result == null) {
                result = new ArrayList<>(drops.subList(0, index));
            }
            for (CoinMap.Plan plan : plans) {
                ItemStack rebuilt = build(plan);
                result.add(rebuilt != null ? rebuilt : stack);
            }
        }
        List<ItemStack> out = withFloor(result != null ? result : drops, floorTier,
                ladders, multiplier);
        logFunnel(dimensionId, frieza, ladders, entity, rolled, out);
        traceLeak(out, dimensionId, frieza, ladders, zeniOnly, entity);
        return out;
    }

    /**
     * The issue #65 positive record: one INFO line for every funnel
     * invocation, so a coin-dropping kill either shows its input, ladders
     * and output or - by its absence - proves the handler never ran. The
     * probes keep carrying the config reads on impossible states; this
     * line carries the ordinary ones.
     *
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @param ladders     the kill's resolved ladders
     * @param entity      the dying entity, or null when a caller has none
     * @param rolled      the roll as Lightman produced it
     * @param out         the stacks that hit the ground
     */
    private static void logFunnel(String dimensionId, boolean frieza,
            DropCurrency.Ladders ladders, Entity entity, List<ItemStack> rolled,
            List<ItemStack> out) {
        DragonMineZLightmans.LOGGER.info(
                "Drop funnel: entity={} dim={} frieza={} ladders=({},{}) "
                        + "in=[{}] out=[{}]",
                entity == null ? "unknown"
                        : BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()),
                dimensionId, frieza, ladders.first(), ladders.second(),
                describe(rolled), describe(out));
    }

    /**
     * The kill's tier floor (issue #47): a qualifying roll that holds no
     * money at all still pays - one coin of the kill's tier, taken from
     * Lightman's own {@code lootItemT*} config so it is the very item his
     * pools would have rolled, denominated through the kill's ladders like
     * any other stack, with a stock-multiplier retry so scaling can never
     * round the guarantee away. Only while this mod's Zeni drops are on:
     * stock stances keep Lightman's chance behaviour, and a roll that
     * already holds money is never topped up.
     *
     * @param drops      the roll after the rewrite
     * @param floorTier  the kill's tier, 1-6; zero pays no floor
     * @param ladders    the kill's ladders
     * @param multiplier the stat scaling factor (issue #17)
     * @return the drops, with the floor appended when they held no money
     */
    private static List<ItemStack> withFloor(List<ItemStack> drops, int floorTier,
            DropCurrency.Ladders ladders, double multiplier) {
        if (floorTier < 1 || floorTier > 6 || !ServerConfig.zeniDrops()
                || holdsMoney(drops)) {
            return drops;
        }
        Item tierItem = tierItem(floorTier);
        if (tierItem == null || tierItem == Items.AIR) {
            // The tier pays nothing by admin choice; the config wins.
            return drops;
        }
        ItemStack raw = new ItemStack(tierItem);
        List<CoinMap.Plan> plans = plansFor(raw, ladders, multiplier);
        if (plans == null) {
            // The tier coin passes through as itself: it already is money.
            return append(drops, raw);
        }
        if (plans.isEmpty()) {
            plans = plansFor(raw, ladders, 1.0D);
            if (plans == null) {
                return append(drops, raw);
            }
        }
        List<ItemStack> result = drops;
        for (CoinMap.Plan plan : plans) {
            ItemStack built = build(plan);
            if (built != null) {
                result = append(result, built);
            }
        }
        return result;
    }

    /** Whether a roll already carries money of any chain. */
    private static boolean holdsMoney(List<ItemStack> drops) {
        for (ItemStack stack : drops) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof AncientCoinItem) {
                return true;
            }
            if (CoinAPI.getApi().ChainDataOfCoin(stack) != null) {
                return true;
            }
        }
        return false;
    }

    /** Lightman's configured coin for one loot tier, or null when unset. */
    private static Item tierItem(int floorTier) {
        return switch (floorTier) {
            case 1 -> LCConfig.COMMON.lootItem1.get();
            case 2 -> LCConfig.COMMON.lootItem2.get();
            case 3 -> LCConfig.COMMON.lootItem3.get();
            case 4 -> LCConfig.COMMON.lootItem4.get();
            case 5 -> LCConfig.COMMON.lootItem5.get();
            default -> LCConfig.COMMON.lootItem6.get();
        };
    }

    /**
     * The tier Lightman's pools would roll for this entity (issue #47):
     * its pool level's loot table path carries the tier, and a mob with no
     * pool level - outside the droplists entirely - earns no floor.
     *
     * @param entity the dying entity
     * @return the tier to floor at, or zero for none
     */
    private static int floorTierFor(Entity entity) {
        EntityPoolLevel level = LootManager.GetEntityPoolLevel(entity.getType());
        if (level == null) {
            return 0;
        }
        Matcher matcher = TIER_PATH.matcher(level.lootTable.getPath());
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    /** One stack appended without disturbing the list it came from. */
    private static List<ItemStack> append(List<ItemStack> drops, ItemStack stack) {
        List<ItemStack> result = new ArrayList<>(drops);
        result.add(stack);
        return result;
    }

    /**
     * The issue #58 output-side leak warning: fires only when {@link
     * DropTrace} says the kill's ladders paid no standard leg yet the
     * output still holds a standard coin - a full pass-through or the
     * tier floor's raw append after a missed chain lookup.
     *
     * @param out         the final drops, floor included
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @param ladders     the kill's resolved ladders
     * @param pureZeni    whether those ladders collapsed to Zeni
     * @param entity      the dying entity, or null when a caller has none
     */
    private static void traceLeak(List<ItemStack> out, String dimensionId,
            boolean frieza, DropCurrency.Ladders ladders, boolean pureZeni,
            Entity entity) {
        boolean paying = DropTrace.isStandardPaying(ladders.first())
                || DropTrace.isStandardPaying(ladders.second());
        boolean outputStandard = false;
        for (ItemStack stack : out) {
            if (DropTrace.isStandardCoin(idOf(stack))) {
                outputStandard = true;
                break;
            }
        }
        if (!DropTrace.traceLeaked(paying, outputStandard)) {
            return;
        }
        warnKill("leaked standard coins past non-standard ladders",
                dimensionId, frieza, ladders, pureZeni, entity, out);
    }

    /**
     * One anomaly line (issues #56 and #58): the reason plus every field
     * that separates the surviving hypotheses - capture lost, chain lookup
     * empty on the server, a config read that disagrees with the file.
     *
     * @param reason      what the probe caught
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @param ladders     the kill's resolved ladders
     * @param pureZeni    whether those ladders collapsed to Zeni
     * @param entity      the dying entity, or null when a caller has none
     * @param stacks      the stacks to name in the line
     */
    private static void warnKill(String reason, String dimensionId, boolean frieza,
            DropCurrency.Ladders ladders, boolean pureZeni, Entity entity,
            List<ItemStack> stacks) {
        ItemStack standard = null;
        for (ItemStack stack : stacks) {
            if (DropTrace.isStandardCoin(idOf(stack))) {
                standard = stack;
                break;
            }
        }
        ChainData chain = standard == null ? null
                : CoinAPI.getApi().ChainDataOfCoin(standard);
        String lookup = standard == null ? "none"
                : (chain == null ? "null" : chain.chain);
        DragonMineZLightmans.LOGGER.warn(
                "Drop funnel {} (issues #56/#58/#60): entity={} dim={} frieza={} "
                        + "zeniEnabled={} dokuro={} pol={} zeniDrops={} "
                        + "ladders=({},{}) pureZeni={} firstStandard={} "
                        + "chainLookup={} stacks=[{}]",
                reason,
                entity == null ? "unknown"
                        : BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()),
                dimensionId, frieza, ServerConfig.zeniEnabled(),
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled(),
                ServerConfig.zeniDrops(), ladders.first(), ladders.second(),
                pureZeni, standard == null ? "none" : idOf(standard), lookup,
                describe(stacks));
    }

    /** One stack's registry id ({@code namespace:path}). */
    private static String idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** One roll as {@code id xcount} entries, for a trace line. */
    private static String describe(List<ItemStack> drops) {
        StringBuilder text = new StringBuilder();
        for (ItemStack stack : drops) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(idOf(stack)).append(" x").append(stack.getCount());
        }
        return text.toString();
    }

    /**
     * The coin plans one rolled stack becomes on its kill's ladders and
     * multiplier: null to pass it through untouched, an empty list when
     * scaling rounds it to nothing (the stack drops nothing), otherwise
     * the scaled worth split across both shares.
     *
     * @param stack      one rolled drop
     * @param ladders    the kill's ladders
     * @param multiplier the stat scaling factor (issue #17)
     * @return the plans, null for a pass-through, empty for a scaled wipe
     */
    private static List<CoinMap.Plan> plansFor(ItemStack stack,
            DropCurrency.Ladders ladders, double multiplier) {
        if (stack.isEmpty()) {
            return null;
        }
        long worth = worthOf(stack, ladders, multiplier);
        if (worth <= 0L) {
            return null;
        }
        long scaled = Math.round(worth * multiplier);
        if (scaled <= 0L) {
            return List.of();
        }
        DropCurrency.Shares shares = ladders.partition(scaled);
        List<CoinMap.Plan> plans = new ArrayList<>();
        plans.addAll(DropCurrency.decompose(shares.first(), ladders.first()));
        plans.addAll(DropCurrency.decompose(shares.second(), ladders.second()));
        return plans;
    }

    /**
     * What one rolled stack is worth on this kill's ladders, or a negative
     * number to pass it through (issue #16): standard-chain coins only when
     * the ladders are not pure Zeni <em>or scaling moved the worth</em>
     * (issue #17), the side chains only when their emission toggle is off,
     * antique coins by their count when the antique chain is off. Antique
     * money has no ladder - its core value is its count - so that
     * conversion is the one 1:1 mapping in the funnel.
     *
     * @param stack      one rolled drop
     * @param ladders    the kill's ladders
     * @param multiplier the stat scaling factor (issue #17)
     * @return the worth in chain base units, or negative for a pass-through
     */
    private static long worthOf(ItemStack stack, DropCurrency.Ladders ladders,
            double multiplier) {
        boolean zeniOnly = !ladders.isSplit()
                && (CurrencyMatrix.LC_MAIN_CHAIN.equals(ladders.first())
                        || CurrencyChainSpec.ZENI_CHAIN.equals(ladders.first()));
        if (stack.getItem() instanceof AncientCoinItem) {
            return ServerConfig.antiqueEnabled() ? -1L : stack.getCount();
        }
        ChainData chain = CoinAPI.getApi().ChainDataOfCoin(stack);
        if (chain == null) {
            return -1L;
        }
        if (CurrencyMatrix.LC_MAIN_CHAIN.equals(chain.chain)
                || CurrencyChainSpec.ZENI_CHAIN.equals(chain.chain)) {
            if (zeniOnly && multiplier == 1.0D) {
                return -1L;
            }
        } else if ("chocolate_coins".equals(chain.chain)) {
            if (ServerConfig.chocolateEnabled()) {
                return -1L;
            }
        } else if ("emeralds".equals(chain.chain)) {
            if (ServerConfig.emeraldsEnabled()) {
                return -1L;
            }
        } else {
            return -1L;
        }
        CoinEntry entry = chain.findEntry(stack.getItem());
        if (entry == null || entry.isSideChain()) {
            return -1L;
        }
        long worth = entry.getCoreValue() * (long) stack.getCount();
        return worth > 0L ? worth : -1L;
    }

    /**
     * The stat multiplier for the dying entity (issue #17): DragonMineZ's
     * own battle power when its systems manage the mob, vanilla health and
     * attack otherwise, both bounded by the effective band - the
     * datapack's tuning inside the config clamps (issue #35) - and exactly
     * 1.0 (stock) when scaling is off or the entity carries no stats at
     * all.
     *
     * @param entity the dying entity
     * @return the multiplier to scale the rolled worth by
     */
    private static double multiplierFor(Entity entity) {
        if (!ServerConfig.dropStatScaling() || !(entity instanceof LivingEntity living)) {
            return 1.0D;
        }
        DropScalingTuning.Resolved tuning = DropScalingTuning.effective();
        if (MobBattlePowerHelper.isDmzManaged(living)) {
            return DropScaling.fromBattlePower(MobBattlePowerHelper.calculate(living),
                    tuning.baseline(), tuning.stepPerDecade(), tuning.min(), tuning.max());
        }
        return DropScaling.fromVanillaStats(
                living.getAttributeValue(Attributes.MAX_HEALTH),
                living.getAttributeValue(Attributes.ATTACK_DAMAGE),
                tuning.min(), tuning.max());
    }

    /** The real stack for one plan, or null when the id is not registered. */
    private static ItemStack build(CoinMap.Plan plan) {
        Item item = BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.parse(plan.itemId()))
                .orElse(null);
        if (item == null) {
            return null;
        }
        return new ItemStack(item, plan.count());
    }
}
