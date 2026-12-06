package org.bitwisemadness.dragonminezlightmans.loot;

import com.dragonminez.common.init.entities.MobBattlePowerHelper;
import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.coin.CoinEntry;
import io.github.lightman314.lightmanscurrency.common.items.AncientCoinItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 */
public final class CoinDropRewrite {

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
     * scaled by the entity's stats (issue #17).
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
                DropTags.isFrieza(entity), multiplierFor(entity));
    }

    /**
     * Rewrites one death's rolled drops unscaled - the pre-#17 contract,
     * for callers and tests that do not read stats.
     *
     * @param drops       the stacks Lightman is about to drop
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @return the rewritten stacks, or the original list when unchanged
     */
    public static List<ItemStack> rewrite(List<ItemStack> drops, String dimensionId,
            boolean frieza) {
        return rewrite(drops, dimensionId, frieza, 1.0D);
    }

    /**
     * Rewrites one death's rolled drops for a dimension, Frieza status and
     * stat multiplier - the currency toggles are read live here, at the
     * moment of the kill.
     *
     * @param drops       the stacks Lightman is about to drop
     * @param dimensionId the dying entity's dimension
     * @param frieza      whether the type is in {@code frieza_forces}
     * @param multiplier  the stat scaling factor (issue #17); 1.0 is stock
     * @return the rewritten stacks, or the original list when unchanged
     */
    public static List<ItemStack> rewrite(List<ItemStack> drops, String dimensionId,
            boolean frieza, double multiplier) {
        drops = suppress(drops, ServerConfig.suppressChocolateDrops(),
                ServerConfig.suppressAntiqueDrops());
        if (!ServerConfig.zeniEnabled()) {
            // Issue #16: with the bridge off nothing re-denominates.
            return drops;
        }
        DropCurrency.Ladders ladders = DropCurrency.laddersFor(dimensionId, frieza,
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled(),
                ServerConfig.zeniDrops());
        boolean zeniOnly = !ladders.isSplit()
                && (CurrencyMatrix.LC_MAIN_CHAIN.equals(ladders.first())
                        || CurrencyChainSpec.ZENI_CHAIN.equals(ladders.first()));
        if (zeniOnly && ServerConfig.chocolateEnabled() && ServerConfig.antiqueEnabled()
                && ServerConfig.emeraldsEnabled() && multiplier == 1.0D) {
            // Main into main is the identity (and scaling has not moved the
            // worth), every side chain is stock: nothing in this roll can
            // change, so the original list stands.
            return drops;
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
        return result != null ? result : drops;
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
     * attack otherwise, both clamped by config - and exactly 1.0 (stock)
     * when scaling is off or the entity carries no stats at all.
     *
     * @param entity the dying entity
     * @return the multiplier to scale the rolled worth by
     */
    private static double multiplierFor(Entity entity) {
        if (!ServerConfig.dropStatScaling() || !(entity instanceof LivingEntity living)) {
            return 1.0D;
        }
        if (MobBattlePowerHelper.isDmzManaged(living)) {
            return DropScaling.fromBattlePower(MobBattlePowerHelper.calculate(living),
                    ServerConfig.dropScalingMin(), ServerConfig.dropScalingMax());
        }
        return DropScaling.fromVanillaStats(
                living.getAttributeValue(Attributes.MAX_HEALTH),
                living.getAttributeValue(Attributes.ATTACK_DAMAGE),
                ServerConfig.dropScalingMin(), ServerConfig.dropScalingMax());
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
