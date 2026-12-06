package org.bitwisemadness.dragonminezlightmans.loot;

import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.coin.CoinEntry;
import io.github.lightman314.lightmanscurrency.common.items.AncientCoinItem;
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
 * The post-roll currency rewrite (issues #3 and #16): the coin stacks
 * Lightman's loot rolled are re-denominated into the dying entity's ladder
 * - the region matrix, Frieza's army-wage override ahead of it, each share
 * through its own currency toggle - with the worth preserved exactly.
 *
 * <p>Eligibility is Lightman's own data plus issue #16's emission switches:
 * standard-chain core coins rewrite whenever the ladders are not pure Zeni
 * (re-denominating main into main is the identity), the disabled side
 * chains - chocolate, emeralds, antique - rewrite whenever their toggle is
 * off, and everything else (enabled side chains, other event chains,
 * off-ladder stacks) passes through untouched. With {@code zeniEnabled}
 * off the whole bridge stands down and the original list is returned. A
 * kill whose roll changes nothing returns the original list too, so a
 * no-op transform never rebuilds anything. {@link DropCapture} supplies
 * the entity - this runs inside {@code LootManager.DropEntityLoot}, below
 * the gate that recorded it.</p>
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
        if (!ServerConfig.zeniEnabled()) {
            // Issue #16: with the bridge off nothing re-denominates.
            return drops;
        }
        DropCurrency.Ladders ladders = DropCurrency.laddersFor(dimensionId, frieza,
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled());
        boolean zeniOnly = !ladders.isSplit()
                && CurrencyMatrix.ZENI_CHAIN.equals(ladders.first());
        if (zeniOnly && ServerConfig.chocolateEnabled() && ServerConfig.antiqueEnabled()
                && ServerConfig.emeraldsEnabled()) {
            // Main into main is the identity and every side chain is stock:
            // nothing in this roll can change, so the original list stands.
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
        long worth = worthOf(stack, ladders);
        if (worth <= 0L) {
            return null;
        }
        DropCurrency.Shares shares = ladders.partition(worth);
        List<CoinMap.Plan> plans = new ArrayList<>();
        plans.addAll(DropCurrency.decompose(shares.first(), ladders.first()));
        plans.addAll(DropCurrency.decompose(shares.second(), ladders.second()));
        return plans;
    }

    /**
     * What one rolled stack is worth on this kill's ladders, or a negative
     * number to pass it through (issue #16): standard-chain coins only when
     * the ladders are not pure Zeni, the side chains only when their
     * emission toggle is off, antique coins by their count when the antique
     * chain is off. Antique money has no ladder - its core value is its
     * count - so that conversion is the one 1:1 mapping in the funnel.
     *
     * @param stack   one rolled drop
     * @param ladders the kill's ladders
     * @return the worth in chain base units, or negative for a pass-through
     */
    private static long worthOf(ItemStack stack, DropCurrency.Ladders ladders) {
        boolean zeniOnly = !ladders.isSplit()
                && CurrencyMatrix.ZENI_CHAIN.equals(ladders.first());
        if (stack.getItem() instanceof AncientCoinItem) {
            return ServerConfig.antiqueEnabled() ? -1L : stack.getCount();
        }
        ChainData chain = CoinAPI.getApi().ChainDataOfCoin(stack);
        if (chain == null) {
            return -1L;
        }
        if (CurrencyMatrix.ZENI_CHAIN.equals(chain.chain)) {
            if (zeniOnly) {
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
