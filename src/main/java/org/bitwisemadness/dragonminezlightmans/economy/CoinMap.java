package org.bitwisemadness.dragonminezlightmans.economy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;

/**
 * The emerald-to-coin conversion (issue #1): emeralds in a DMZ or DMZ
 * Sparking trade become the matching-tier coin of the merchant's ladder,
 * 1:1, and emerald blocks become nine coins - both sides of the offer,
 * counts and NBT preserved, every other item untouched.
 *
 * <p>The decision layer is {@link #planFor(String, int, String)}: a pure
 * (item id, count, ladder) -&gt; (coin id, count) lookup the unit suite pins
 * without Minecraft. This class adds the registry and the offer wrappers the
 * mixins call: {@link #convert(MerchantOffer, ResourceKey)} rebuilds an
 * offer from its raw stacks (never the demand-priced view), and
 * {@link #convertAll(MerchantOffers, ResourceKey)} walks a built list.
 * Conversion is idempotent - a coin stack plans to nothing - and the
 * currency toggles are applied once, by {@link CurrencyMatrix#chainFor}.</p>
 */
public final class CoinMap {

    /** The only item this conversion touches, as a registry id. */
    public static final String EMERALD_ID = "minecraft:emerald";

    /** The block form DMZ Sparking prices large costs with. */
    public static final String EMERALD_BLOCK_ID = "minecraft:emerald_block";

    /** Value parity: one emerald block is nine emeralds is nine coins. */
    public static final int EMERALDS_PER_BLOCK = 9;

    /**
     * The pure conversion decision: which coin stack an (item id, count)
     * becomes on a ladder, or {@code null} to leave the stack alone.
     *
     * @param itemId  the source item's registry id
     * @param count   the source stack's count
     * @param chainId the resolved ladder (toggles already applied)
     * @return the target coin id and count, or null for a pass-through
     */
    public static Plan planFor(String itemId, int count, String chainId) {
        if (count <= 0) {
            return null;
        }
        if (EMERALD_ID.equals(itemId)) {
            return new Plan(CurrencyMatrix.coinItemId(chainId, "emerald"), count);
        }
        if (EMERALD_BLOCK_ID.equals(itemId)) {
            return new Plan(CurrencyMatrix.coinItemId(chainId, "emerald"),
                    count * EMERALDS_PER_BLOCK);
        }
        return null;
    }

    /**
     * Converts one stack on the given ladder: emeralds become the ladder's
     * emerald-tier coin at 1:1, emerald blocks become nine coins, NBT is
     * carried across, and every other stack is returned untouched (the same
     * instance, so callers can compare by identity).
     *
     * @param stack     the stack to convert
     * @param dimension the merchant's dimension
     * @return the coin stack, or the original stack when it is not emeralds
     */
    public static ItemStack convert(ItemStack stack, ResourceKey<Level> dimension) {
        if (stack.isEmpty()) {
            return stack;
        }
        String chainId = CurrencyMatrix.chainFor(dimension.location().toString(),
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled());
        return convert(stack, chainId);
    }

    /** Stack-level conversion once the ladder is resolved (registry lookup + NBT copy). */
    private static ItemStack convert(ItemStack stack, String chainId) {
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        Plan plan = planFor(itemId, stack.getCount(), chainId);
        if (plan == null) {
            return stack;
        }
        Item target = BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.parse(plan.itemId()))
                .orElse(null);
        if (target == null || target == stack.getItem()) {
            return stack;
        }
        ItemStack converted = new ItemStack(target, plan.count());
        if (stack.hasTag()) {
            converted.setTag(stack.getTag().copy());
        }
        return converted;
    }

    /**
     * Converts one built offer on the merchant's dimension. The offer is
     * rebuilt from its <em>raw</em> stacks ({@code getBaseCostA} - never the
     * demand-priced {@code getCostA} view) with uses, max uses, xp, price
     * multiplier, demand and the special-price diff preserved; an offer with
     * no emeralds anywhere is returned unchanged (same instance).
     *
     * @param offer     the built offer
     * @param dimension the merchant's dimension
     * @return the converted offer, or the original when nothing emerald is in it
     */
    public static MerchantOffer convert(MerchantOffer offer, ResourceKey<Level> dimension) {
        if (offer == null) {
            return null;
        }
        String chainId = CurrencyMatrix.chainFor(dimension.location().toString(),
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled());
        ItemStack costA = convert(offer.getBaseCostA(), chainId);
        ItemStack costB = convert(offer.getCostB(), chainId);
        ItemStack result = convert(offer.getResult(), chainId);
        if (costA == offer.getBaseCostA() && costB == offer.getCostB()
                && result == offer.getResult()) {
            return offer;
        }
        MerchantOffer converted = new MerchantOffer(costA, costB, result,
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
     * @param offers     the built list (the live {@link MerchantOffers})
     * @param dimension  the merchant's dimension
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

    /**
     * A pure conversion decision - target coin id plus count. Deliberately
     * Minecraft-free so the unit suite can pin emerald-only behaviour,
     * 1:1 counts and the block rule without a registry.
     *
     * @param itemId the target coin's registry id
     * @param count  the target stack's count
     */
    public record Plan(String itemId, int count) {
    }

    private CoinMap() {
    }
}
