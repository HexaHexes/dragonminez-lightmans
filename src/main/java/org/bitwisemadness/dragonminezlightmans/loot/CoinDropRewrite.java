package org.bitwisemadness.dragonminezlightmans.loot;

import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.coin.CoinEntry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.economy.CoinMap;
import org.bitwisemadness.dragonminezlightmans.economy.CurrencyMatrix;
import org.bitwisemadness.dragonminezlightmans.economy.DropCurrency;

/**
 * The post-roll currency rewrite (issue #3): the coin stacks Lightman's
 * loot rolled are re-denominated into the dying entity's ladder - the
 * region matrix, Frieza's army-wage override ahead of it, each share
 * through its own currency toggle - with the worth preserved exactly.
 *
 * <p>Eligibility is Lightman's own data: only standard-chain core coins
 * rewrite. Chocolate and antique coins, side chains and event chains pass
 * through untouched, as do off-ladder stacks. A kill whose ladders collapse
 * to Zeni returns the original list, so a no-op transform never rebuilds
 * anything; otherwise the list is rebuilt lazily, one pass-through at a
 * time, only as far as the first real conversion. {@link DropCapture}
 * supplies the entity - this runs inside {@code LootManager.DropEntityLoot},
 * below the gate that recorded it.</p>
 */
public final class CoinDropRewrite {

    private CoinDropRewrite() {
    }

    /**
     * Rewrites one death's rolled drops on the dying entity's dimension.
     *
     * @param drops  the stacks Lightman is about to drop
     * @param entity the dying entity; null passes the drops through
     * @return the rewritten stacks, or the original list when unchanged
     */
    public static List<ItemStack> rewrite(List<ItemStack> drops, Entity entity) {
        if (entity == null) {
            return drops;
        }
        return rewrite(drops, entity.level().dimension().location().toString(),
                DropTags.isFrieza(entity));
    }

    /**
     * Rewrites one death's rolled drops for a dimension and Frieza status -
     * the currency toggles are read live here, at the moment of the kill.
     *
     * @param drops       the stacks Lightman is about to drop
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @return the rewritten stacks, or the original list when unchanged
     */
    public static List<ItemStack> rewrite(List<ItemStack> drops, String dimensionId,
            boolean frieza) {
        DropCurrency.Ladders ladders = DropCurrency.laddersFor(dimensionId, frieza,
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled());
        if (!ladders.isSplit() && CurrencyMatrix.ZENI_CHAIN.equals(ladders.first())) {
            return drops;
        }
        List<ItemStack> result = null;
        for (int index = 0; index < drops.size(); index++) {
            ItemStack stack = drops.get(index);
            List<CoinMap.Plan> plans = plansFor(stack, ladders);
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
        return result != null ? result : drops;
    }

    /**
     * The coin plans one rolled stack becomes on its kill's ladders, or
     * null to pass the stack through untouched.
     *
     * @param stack   one rolled drop
     * @param ladders the kill's ladders
     * @return the plans for both shares, or null for a pass-through
     */
    private static List<CoinMap.Plan> plansFor(ItemStack stack, DropCurrency.Ladders ladders) {
        if (stack.isEmpty()) {
            return null;
        }
        ChainData chain = CoinAPI.getApi().ChainDataOfCoin(stack);
        if (chain == null || !CurrencyMatrix.ZENI_CHAIN.equals(chain.chain) || chain.isEvent) {
            return null;
        }
        CoinEntry entry = chain.findEntry(stack.getItem());
        if (entry == null || entry.isSideChain()) {
            return null;
        }
        long worth = entry.getCoreValue() * (long) stack.getCount();
        if (worth <= 0L) {
            return null;
        }
        DropCurrency.Shares shares = ladders.partition(worth);
        List<CoinMap.Plan> plans = new ArrayList<>();
        plans.addAll(DropCurrency.decompose(shares.first(), ladders.first()));
        plans.addAll(DropCurrency.decompose(shares.second(), ladders.second()));
        return plans;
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
