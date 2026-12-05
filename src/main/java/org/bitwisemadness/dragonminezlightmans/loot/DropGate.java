package org.bitwisemadness.dragonminezlightmans.loot;

/**
 * The humanoid gate (issue #3), pure: with the toggle on, only entity types
 * in {@code #dragonminez_lightmans:coin_drop_humanoids} may reach Lightman's
 * drop logic; with it off, Lightman's stock droplist decides alone. Free of
 * Minecraft classes so the unit suite pins both states without a game
 * runtime; {@code LootDropMixin} applies it at the funnel's head, where
 * cancelling costs nothing Lightman's own client, spawner and fake-player
 * checks would not have cost later.
 */
public final class DropGate {

    private DropGate() {
    }

    /**
     * Whether Lightman's drop logic may run for one dying entity.
     *
     * @param humanoidDropsOnly the {@code humanoidDropsOnly} toggle
     * @param inHumanoidTag     whether the entity's type is in the tag
     * @return false only when the toggle is on and the type is untagged
     */
    public static boolean allows(boolean humanoidDropsOnly, boolean inHumanoidTag) {
        return !humanoidDropsOnly || inHumanoidTag;
    }
}
