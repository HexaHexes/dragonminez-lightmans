package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Static invoker for the purchase packet's private cost computation:
 * the Zeni payment mixin needs the stock TP price - and its {@code -1}
 * "not purchasable" sentinel - exactly as DMZ computes it. Static
 * target means a static invoker method: callers invoke it directly, so
 * no cast (and no SpotBugs unconfirmed-cast) is involved.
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
}
