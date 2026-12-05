package org.bitwisemadness.dragonminezlightmans.loot;

import net.minecraft.world.entity.Entity;

/**
 * The entity of the death currently crossing Lightman's drop funnel (issue
 * #3). The gate runs in {@code LootManager.onEntityDeath} while the coin
 * rewrite runs deeper, inside {@code DropEntityLoot}, where the entity is
 * two frames out of reach - a thread-local bridges the two without
 * changing Lightman's signatures. It is set only after the gate passes and
 * released on every return path, so a cancelled death never reads or
 * writes it and a stale value can never be observed by the rewrite.
 */
public final class DropCapture {

    private static final ThreadLocal<Entity> CURRENT = new ThreadLocal<>();

    private DropCapture() {
    }

    /** Records the entity of the death being processed. */
    public static void set(Entity entity) {
        if (entity == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(entity);
        }
    }

    /** The recorded entity, or null when no gated death is in flight. */
    public static Entity get() {
        return CURRENT.get();
    }

    /** Forgets the recorded entity - every funnel return calls this. */
    public static void clear() {
        CURRENT.remove();
    }
}
