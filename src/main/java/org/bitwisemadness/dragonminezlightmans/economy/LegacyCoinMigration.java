package org.bitwisemadness.dragonminezlightmans.economy;

import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;

/**
 * Legacy coin migration (issue #39, workstream 6): Lightman's standard
 * coins become this mod's Zeni coins, tier for tier - the ladders share
 * the pack's x100 steps, so one copper coin becomes one {@code zeni_copper}
 * and worth is preserved exactly - at the two touch points the owner
 * ruled: a player's inventory on login, and any container they open
 * (chests, barrels, shulkers, hoppers, Lightman's own coin chests - any
 * menu, converted slot by slot).
 *
 * <p>Rulings encoded here: <b>only the normal coins migrate</b> - the
 * six standard-chain ids map, chocolate and antique never do (they belong
 * to the suppression path); and the toggle defaults <b>on</b>, so the
 * out-of-the-box pack is pure Zeni. Conversion is naturally idempotent -
 * a converted stack is already Zeni, so a second login or reopen changes
 * nothing - and any NBT the legacy stack carried travels with it.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LegacyCoinMigration {

    /** Lightman's standard coins -> this mod's Zeni, tier for tier. */
    private static final Map<String, String> LEGACY_TO_ZENI = Map.of(
            "lightmanscurrency:coin_copper", "dragonminez_lightmans:zeni_copper",
            "lightmanscurrency:coin_iron", "dragonminez_lightmans:zeni_iron",
            "lightmanscurrency:coin_gold", "dragonminez_lightmans:zeni_gold",
            "lightmanscurrency:coin_emerald", "dragonminez_lightmans:zeni_emerald",
            "lightmanscurrency:coin_diamond", "dragonminez_lightmans:zeni_diamond",
            "lightmanscurrency:coin_netherite", "dragonminez_lightmans:zeni_netherite");

    private LegacyCoinMigration() {
    }

    /** Converts the joining player's whole inventory (server side only). */
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!ServerConfig.migrateLegacyCoins()) {
            return;
        }
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide) {
            return;
        }
        int changed = convert(player.getInventory());
        if (changed > 0) {
            DragonMineZLightmans.LOGGER.info(
                    "Converted {} legacy coin stack(s) to Zeni for {}",
                    changed, player.getName().getString());
        }
    }

    /** Converts the container's slots the player just opened (server side only). */
    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (!ServerConfig.migrateLegacyCoins()) {
            return;
        }
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide) {
            return;
        }
        AbstractContainerMenu menu = event.getContainer();
        int changed = convertMenu(menu);
        if (changed > 0) {
            menu.broadcastChanges();
        }
    }

    /**
     * Replaces every legacy stack in one container, slot by slot.
     *
     * @param container the inventory or chest being converted
     * @return how many slots changed
     */
    static int convert(Container container) {
        int changed = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack replacement = replacementFor(container.getItem(slot));
            if (replacement != null) {
                container.setItem(slot, replacement);
                changed++;
            }
        }
        return changed;
    }

    /**
     * Replaces every legacy stack across an open menu's slots - chest
     * slots and the player's own inventory slots alike (the conversion is
     * idempotent, so the overlap with a login conversion is harmless).
     *
     * @param menu the menu the player just opened
     * @return how many slots changed
     */
    static int convertMenu(AbstractContainerMenu menu) {
        int changed = 0;
        for (Slot slot : menu.slots) {
            ItemStack replacement = replacementFor(slot.getItem());
            if (replacement != null) {
                slot.container.setItem(slot.index, replacement);
                changed++;
            }
        }
        return changed;
    }

    /**
     * The Zeni twin of one stack, or null when the stack is not one of
     * Lightman's six standard coins (chocolate, antique, this mod's own
     * coins and everything else pass through untouched).
     *
     * @param stack one slot's contents
     * @return the replacement stack, or null for a pass-through
     */
    static ItemStack replacementFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        String legacyId = BuiltInRegistries.ITEM.getKey(stack.getItem())
                .toString();
        String zeniId = LEGACY_TO_ZENI.get(legacyId);
        if (zeniId == null) {
            return null;
        }
        Item zeni = BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.parse(zeniId))
                .orElse(null);
        if (zeni == null) {
            return null;
        }
        ItemStack replacement = new ItemStack(zeni, stack.getCount());
        if (stack.hasTag()) {
            replacement.setTag(stack.getTag().copy());
        }
        return replacement;
    }
}
