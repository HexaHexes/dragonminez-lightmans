package org.bitwisemadness.dragonminezlightmans.economy;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;

/**
 * The emerald-to-coin conversion (issues #1, #20 and #28): emeralds in a
 * DMZ, Sparking or vanilla trade become ladder coins at the merchant's
 * spread - 800 chain units per emerald on what you buy, 500 on what you
 * sell - and the value decomposes into denominations across the offer's
 * free slots, so a 16-emerald trade hands over a gold and twenty-eight
 * iron rather than one flat stack.
 *
 * <p>Issue #28 prices the trade from the goods instead of the emeralds
 * where the yen table says so: a buy's emerald component becomes the
 * focal item's worth ({@link YenPrices} override, or the offer-derived
 * figure - which at the 800 rate is arithmetically the emerald math
 * below, so untabled items are unchanged), and a sell's emerald payout
 * becomes the goods' worth x 500/800. Non-emerald cost stacks stay
 * barter; dynamic prices - rolled enchants, explorer maps, boats, tipped
 * arrows - always fall back to the plain emerald rate.</p>
 *
 * <p>The decision layer is pure: {@link #worthFor(String, int, long)}
 * prices an emerald stack at a rate, {@link #plansForWorth(long, String,
 * int)} denominates a cost across the offer's free slots (exact single
 * tier, exact two-tier split, then nearest expressible value below -
 * never overcharging), and {@link #plansForResult(long, String)}
 * denominates a single-slot result (exact tier, else nearest expressible
 * value, rounding to the closest figure). The offer wrappers keep
 * Lightman's own rebuild contract: {@link #convert(MerchantOffer,
 * ResourceKey)} works from the raw {@code getBaseCostA} - never the
 * demand-priced view - with uses, max uses, xp, price multiplier, demand
 * and special-price diff preserved; an offer with no emeralds anywhere is
 * returned unchanged (same instance), and conversion is idempotent - a
 * coin stack is worth nothing.</p>
 */
public final class CoinMap {

    /** The only item this conversion prices, as a registry id. */
    public static final String EMERALD_ID = "minecraft:emerald";

    /** The block form DMZ Sparking prices large costs with. */
    public static final String EMERALD_BLOCK_ID = "minecraft:emerald_block";

    /** Value parity: one emerald block is nine emeralds' worth. */
    public static final int EMERALDS_PER_BLOCK = 9;

    /** The buyer's side of the merchant spread: units per emerald paid. */
    public static final long COST_RATE = 800L;

    /** The seller's side of the spread: units per emerald received. */
    public static final long RESULT_RATE = 500L;

    private CoinMap() {
    }

    /**
     * What an emerald stack is worth in chain units at a rate - the pure
     * pricing decision the offer rebuild and the unit suite share.
     *
     * @param itemId the source item's registry id
     * @param count  the source stack's count
     * @param rate   chain units per emerald ({@link #COST_RATE} or
     *               {@link #RESULT_RATE})
     * @return the worth in chain units, or null when the stack is not emeralds
     */
    public static Long worthFor(String itemId, int count, long rate) {
        if (count <= 0) {
            return null;
        }
        if (EMERALD_ID.equals(itemId)) {
            return count * rate;
        }
        if (EMERALD_BLOCK_ID.equals(itemId)) {
            return (long) count * EMERALDS_PER_BLOCK * rate;
        }
        return null;
    }

    /**
     * Denominates a worth into at most {@code maxStacks} coin stacks of
     * one ladder, preserving the worth exactly where the slots allow:
     * the highest tier that divides it within a stack first, else an exact
     * two-tier split across both slots (highest leading tier), else the
     * nearest expressible value below - never above, so a price can only
     * ever round down.
     *
     * @param worth     the value to denominate, in chain base units
     * @param chainId   the ladder to denominate on
     * @param maxStacks how many offer slots are free for coins (1 or 2)
     * @return the coin plans, highest tier first; empty for a non-positive worth
     */
    public static List<Plan> plansForWorth(long worth, String chainId, int maxStacks) {
        if (worth <= 0L) {
            return List.of();
        }
        Plan single = exactSingle(worth, chainId);
        if (single != null) {
            return List.of(single);
        }
        if (maxStacks >= 2) {
            List<Plan> pair = exactPair(worth, chainId);
            if (pair != null) {
                return pair;
            }
        }
        Plan below = nearestBelow(worth, chainId);
        return below == null ? List.of() : List.of(below);
    }

    /**
     * Denominates a trade's single result stack: an exact tier when one
     * divides the worth within a stack, else the nearest expressible
     * value - rounding to the closest figure, up or down, because a
     * sell-side override (the diamond's 15,625) must not cliff a full
     * tier down the way a cost's conservative rounding may.
     *
     * @param worth   the result value in chain base units
     * @param chainId the ladder to denominate on
     * @return one coin plan; empty for a non-positive worth
     */
    public static List<Plan> plansForResult(long worth, String chainId) {
        if (worth <= 0L) {
            return List.of();
        }
        Plan single = exactSingle(worth, chainId);
        if (single != null) {
            return List.of(single);
        }
        Plan nearest = nearestAny(worth, chainId);
        return nearest == null ? List.of() : List.of(nearest);
    }

    /** The highest tier dividing the worth with a count inside one stack. */
    private static Plan exactSingle(long worth, String chainId) {
        for (int tier = CurrencyChainSpec.TIERS.size() - 1; tier >= 0; tier--) {
            long unit = CurrencyChainSpec.coreValue(tier);
            if (worth % unit == 0 && worth / unit <= 64L) {
                return plan(chainId, tier, worth / unit);
            }
        }
        return null;
    }

    /** An exact split over two stacks, highest leading tier first. */
    private static List<Plan> exactPair(long worth, String chainId) {
        int tiers = CurrencyChainSpec.TIERS.size();
        for (int high = tiers - 1; high >= 0; high--) {
            long highUnit = CurrencyChainSpec.coreValue(high);
            if (highUnit > worth) {
                continue;
            }
            for (long highCount = Math.min(64L, worth / highUnit); highCount >= 1; highCount--) {
                long rest = worth - highCount * highUnit;
                if (rest == 0) {
                    continue;
                }
                for (int low = tiers - 1; low >= 0; low--) {
                    long lowUnit = CurrencyChainSpec.coreValue(low);
                    if (rest % lowUnit != 0) {
                        continue;
                    }
                    long lowCount = rest / lowUnit;
                    if (lowCount >= 1 && lowCount <= 64L) {
                        List<Plan> plans = new ArrayList<>(2);
                        plans.add(plan(chainId, high, highCount));
                        plans.add(plan(chainId, low, lowCount));
                        return plans;
                    }
                }
            }
        }
        return null;
    }

    /** The largest expressible value that does not exceed the worth. */
    private static Plan nearestBelow(long worth, String chainId) {
        long bestValue = 0L;
        int bestTier = -1;
        long bestCount = 0L;
        for (int tier = 0; tier < CurrencyChainSpec.TIERS.size(); tier++) {
            long unit = CurrencyChainSpec.coreValue(tier);
            long count = Math.min(worth / unit, 64L);
            if (count >= 1 && count * unit > bestValue) {
                bestValue = count * unit;
                bestTier = tier;
                bestCount = count;
            }
        }
        return bestTier < 0 ? null : plan(chainId, bestTier, bestCount);
    }

    /** The expressible value closest to the worth; ties prefer the lower. */
    private static Plan nearestAny(long worth, String chainId) {
        long bestDiff = Long.MAX_VALUE;
        long bestValue = 0L;
        int bestTier = -1;
        long bestCount = 0L;
        for (int tier = 0; tier < CurrencyChainSpec.TIERS.size(); tier++) {
            long unit = CurrencyChainSpec.coreValue(tier);
            long count = (worth + unit / 2) / unit;
            if (count < 1L) {
                count = 1L;
            }
            if (count > 64L) {
                count = 64L;
            }
            long value = count * unit;
            long diff = Math.abs(value - worth);
            if (diff < bestDiff || (diff == bestDiff && value < bestValue)) {
                bestDiff = diff;
                bestValue = value;
                bestTier = tier;
                bestCount = count;
            }
        }
        return bestTier < 0 ? null : plan(chainId, bestTier, bestCount);
    }

    private static Plan plan(String chainId, int tier, long count) {
        return new Plan(
                CurrencyMatrix.coinItemId(chainId, CurrencyChainSpec.TIERS.get(tier)),
                (int) count);
    }

    /**
     * Whether a stack's price is decided at roll time rather than by the
     * yen table: enchanted gear and tipped arrows carry their price in
     * NBT, explorer maps vary by destination, boats vary by biome in
     * Lightman's vanilla-derived tables.
     *
     * @param stack the offer stack being priced
     * @return true when the stack must keep the plain emerald-rate fallback
     */
    private static boolean isDynamic(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof BoatItem) {
            return true;
        }
        if (stack.getItem() == Items.ENCHANTED_BOOK || stack.getItem() == Items.FILLED_MAP) {
            return true;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return false;
        }
        return tag.contains("Enchantments") || tag.contains("StoredEnchantments")
                || tag.contains("Potion") || tag.contains("CustomPotionEffects");
    }

    /** The goods a sell trade hands over: its first non-emerald cost stack. */
    private static ItemStack sellFocal(ItemStack costA, ItemStack costB) {
        if (worthFor(idOf(costA), costA.getCount(), COST_RATE) == null && !costA.isEmpty()) {
            return costA;
        }
        if (worthFor(idOf(costB), costB.getCount(), COST_RATE) == null && !costB.isEmpty()) {
            return costB;
        }
        return null;
    }

    /**
     * Converts one built offer on the merchant's dimension at the spread.
     * Emerald costs price at {@link #COST_RATE} - or at the yen table's
     * worth of the goods being bought (issue #28) - and may split across
     * both cost slots when the companion slot is free; emerald results
     * price at {@link #RESULT_RATE}, or at the goods' worth x 500/800
     * when the yen table prices them. The offer is rebuilt from its
     * <em>raw</em> stacks with uses, max uses, xp, price multiplier,
     * demand and the special-price diff preserved; an offer with no
     * emeralds anywhere is returned unchanged (same instance).
     *
     * @param offer     the built offer
     * @param dimension the merchant's dimension
     * @return the converted offer, or the original when nothing emerald is in it
     */
    public static MerchantOffer convert(MerchantOffer offer, ResourceKey<Level> dimension) {
        if (offer == null) {
            return null;
        }
        if (!ServerConfig.zeniEnabled()) {
            // Issue #16: the bridge stands down entirely - stock emeralds.
            return offer;
        }
        String chainId = CurrencyMatrix.chainFor(dimension.location().toString(),
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled(),
                ServerConfig.zeniTrades());
        ItemStack baseCostA = offer.getBaseCostA();
        ItemStack costB = offer.getCostB();
        ItemStack result = offer.getResult();

        Long worthA = worthFor(idOf(baseCostA), baseCostA.getCount(), COST_RATE);
        Long worthB = worthFor(idOf(costB), costB.getCount(), COST_RATE);
        Long worthResult = worthFor(idOf(result), result.getCount(), RESULT_RATE);

        // Issue #28: emeralds among the costs price the goods being bought.
        Long buyOverride = null;
        if ((worthA != null || worthB != null) && !isDynamic(result)) {
            buyOverride = YenPrices.overrideFor(result.getItem());
        }

        ItemStack newCostA = baseCostA;
        ItemStack newCostB = costB;
        ItemStack newResult = result;

        if (worthA != null && worthB != null) {
            // Both sides emeralds: one value, two slots to spend it in.
            long value = buyOverride != null
                    ? buyOverride * result.getCount() : worthA + worthB;
            List<Plan> plans = plansForWorth(value, chainId, 2);
            if (!plans.isEmpty()) {
                newCostA = build(plans.get(0), baseCostA);
            }
            newCostB = plans.size() > 1 ? build(plans.get(1), costB) : ItemStack.EMPTY;
        } else if (worthA != null) {
            long value = buyOverride != null ? buyOverride * result.getCount() : worthA;
            int freeSlots = costB.isEmpty() ? 2 : 1;
            List<Plan> plans = plansForWorth(value, chainId, freeSlots);
            if (!plans.isEmpty()) {
                newCostA = build(plans.get(0), baseCostA);
                if (plans.size() > 1) {
                    newCostB = build(plans.get(1), costB);
                }
            }
        } else if (worthB != null) {
            long value = buyOverride != null ? buyOverride * result.getCount() : worthB;
            int freeSlots = baseCostA.isEmpty() ? 2 : 1;
            List<Plan> plans = plansForWorth(value, chainId, freeSlots);
            if (!plans.isEmpty()) {
                newCostB = build(plans.get(0), costB);
                if (plans.size() > 1) {
                    newCostA = build(plans.get(1), baseCostA);
                }
            }
        }

        if (worthResult != null) {
            // Issue #28: a priced sell pays the goods' worth at the spread.
            long value = worthResult;
            ItemStack focal = sellFocal(baseCostA, costB);
            if (focal != null && !isDynamic(focal)) {
                Long override = YenPrices.overrideFor(focal.getItem());
                if (override != null) {
                    value = override * focal.getCount() * RESULT_RATE / COST_RATE;
                }
            }
            List<Plan> plans = plansForResult(value, chainId);
            if (!plans.isEmpty()) {
                newResult = build(plans.get(0), result);
            }
        }

        if (newCostA == baseCostA && newCostB == costB && newResult == result) {
            return offer;
        }
        MerchantOffer converted = new MerchantOffer(newCostA, newCostB, newResult,
                offer.getUses(), offer.getMaxUses(), offer.getXp(),
                offer.getPriceMultiplier(), offer.getDemand());
        converted.setSpecialPriceDiff(offer.getSpecialPriceDiff());
        return converted;
    }

    /**
     * Converts every offer a builder produced, in place. Offers without
     * emeralds keep their identity, so a list of untouched offers is
     * untouched after the walk.
     *
     * @param offers    the built list (the live {@link MerchantOffers})
     * @param dimension the merchant's dimension
     * @return the same list, converted
     */
    public static MerchantOffers convertAll(MerchantOffers offers, ResourceKey<Level> dimension) {
        if (offers == null || offers.isEmpty()) {
            return offers;
        }
        for (int index = 0; index < offers.size(); index++) {
            MerchantOffer offer = offers.get(index);
            MerchantOffer converted = convert(offer, dimension);
            if (converted != offer) {
                offers.set(index, converted);
            }
        }
        return offers;
    }

    /** The real stack for one plan; NBT carries from the emerald it replaced. */
    private static ItemStack build(Plan plan, ItemStack source) {
        Item item = BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.parse(plan.itemId()))
                .orElse(null);
        if (item == null) {
            return source;
        }
        ItemStack built = new ItemStack(item, plan.count());
        if (source.hasTag()) {
            built.setTag(source.getTag().copy());
        }
        return built;
    }

    private static String idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /**
     * A pure conversion decision - target coin id plus count. Deliberately
     * Minecraft-free so the unit suite can pin the spread, the block rule
     * and the slot-aware denomination search without a registry.
     *
     * @param itemId the target coin's registry id
     * @param count  the target stack's count
     */
    public record Plan(String itemId, int count) {
    }
}
