package org.bitwisemadness.dragonminezlightmans.loot;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * The two entity-type tags issue #3 ships: which mobs may pay coin drops
 * ({@code coin_drop_humanoids}) and which carry Frieza's army wages
 * ({@code frieza_forces}). Both are datapack tags - a pack adds or removes
 * entries without a mod update - and both ship with vanilla, DragonMine Z
 * and DMZ Sparking defaults.
 */
public final class DropTags {

    /** The humanoid gate: with {@code humanoidDropsOnly} on, only this tag pays. */
    public static final TagKey<EntityType<?>> HUMANOID_DROPS = TagKey.create(
            Registries.ENTITY_TYPE,
            new ResourceLocation(DragonMineZLightmans.MOD_ID, "coin_drop_humanoids"));

    /** Frieza's forces: their drops follow the army-wage rule, not the matrix. */
    public static final TagKey<EntityType<?>> FRIEZA_FORCES = TagKey.create(
            Registries.ENTITY_TYPE,
            new ResourceLocation(DragonMineZLightmans.MOD_ID, "frieza_forces"));

    private DropTags() {
    }

    /** Whether a dying entity's type is on the humanoid list. */
    public static boolean isHumanoid(Entity entity) {
        return entity.getType().is(HUMANOID_DROPS);
    }

    /** Whether a dying entity's type belongs to Frieza's forces. */
    public static boolean isFrieza(Entity entity) {
        return entity.getType().is(FRIEZA_FORCES);
    }
}
