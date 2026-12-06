package org.bitwisemadness.dragonminezlightmans.gametest;

import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.WishManager;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * Issue #19: the money-wish merge rides DragonMineZ's {@code loadWishes}
 * tail, so a booted server carries every dragon's currency wish in its live
 * list - this proves the mixin applies and merges against a real boot; the
 * shipped data files themselves are pinned by {@code MoneyWishesTest}.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.gradle} in
 * sync with the number of {@code @GameTest} methods across this source
 * set, or the harness fails the run.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MoneyWishGameTests {

    private MoneyWishGameTests() {
    }

    /** Every dragon's list carries its currency wish after the merge. */
    @GameTest(template = "empty")
    public static void money_wishes_merge_into_every_dragon_list(
            GameTestHelper helper) {
        Map<String, List<Wish>> all = WishManager.getAllWishes();
        requireWish(helper, all, "shenron", "wish.shenron.money.name");
        requireWish(helper, all, "porunga", "wish.porunga.money.name");
        requireWish(helper, all, "porunga_daima", "wish.porunga_daima.money.name");
        helper.succeed();
    }

    private static void requireWish(GameTestHelper helper,
            Map<String, List<Wish>> all, String dragon, String name) {
        List<Wish> wishes = all.get(dragon);
        if (wishes == null
                || wishes.stream().noneMatch(wish -> name.equals(wish.getName()))) {
            helper.fail("expected " + name + " in the " + dragon
                    + " wish list, found " + (wishes == null ? "no list"
                            : wishes.stream().map(Wish::getName).toList()));
        }
    }
}
