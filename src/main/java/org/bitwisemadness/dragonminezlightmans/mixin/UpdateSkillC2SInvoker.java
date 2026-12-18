package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Static invokers for the purchase packet's private checks: the Zeni
 * payment mixin needs the stock TP price - and its {@code -1}
 * "not purchasable" sentinel - exactly as DMZ computes it, and the
 * material gate (issue #82) re-runs the stock story-lock check its
 * {@code @Redirect} replaced. Static target means static invoker
 * methods: callers invoke them directly, so no cast (and no SpotBugs
 * unconfirmed-cast) is involved.
 */
@Mixin(value = UpdateSkillC2S.class, remap = false)
public interface UpdateSkillC2SInvoker {

    /**
     * Invokes {@code UpdateSkillC2S.computeTpCost}.
     *
     * @param data the buyer's stats
     * @param skillName the skill
     * @param level the level being bought
     * @return the stock TP cost, or -1 when not purchasable
     */
    @Invoker("computeTpCost")
    static int zeni$computeTpCost(StatsData data, String skillName, int level) {
        throw new AssertionError("mixin invoker not applied");
    }

    /**
     * Invokes {@code UpdateSkillC2S.isFormLocked}: the material gate
     * keeps the stock story lock as its first check (issue #82).
     *
     * @param player the buyer
     * @param data the buyer's stats
     * @param skillName the skill
     * @param level the target level
     * @return true when the stock story lock holds
     */
    @Invoker("isFormLocked")
    static boolean zeni$isFormLocked(ServerPlayer player, StatsData data,
                                     String skillName, int level) {
        throw new AssertionError("mixin invoker not applied");
    }
}
