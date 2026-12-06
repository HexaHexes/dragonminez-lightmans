package org.bitwisemadness.dragonminezlightmans.economy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.display.MoneyDisplay;

/**
 * The tournament purse (issue #18): what a champion wins, in which
 * ladder. The resolution is pure and unit-pinned - an explicit
 * {@code id=amount} config entry when the tournament is known, otherwise
 * difficulty stars x {@code tournamentPursePerStar} (the approved
 * star-scaled fallback) - and the payout is the same greedy decomposition
 * the drops use, handed to the player as coin stacks Lightman's own
 * systems treat as money (quick-loot and wallets deposit them like any
 * drop; Lightman has no money-add command to call - its {@code testGive}
 * hands out items).
 *
 * <p>The currency is the venue's, through {@link CurrencyMatrix} exactly
 * like trades and drops: the crown site passes the ServerLevel the
 * tournament ran in, so an Otherworld bracket pays Zeni and a Namek ring
 * would pay Dokuro.</p>
 */
public final class TournamentPurse {

    private TournamentPurse() {
    }

    /**
     * Parses the config's {@code id=amount} entries into a map, keeping
     * order and skipping anything malformed (no separator, empty id,
     * unparsable or non-positive amount).
     *
     * @param entries the raw config list
     * @return tournament id -> purse in zeni
     */
    public static Map<String, Long> parse(List<? extends String> entries) {
        Map<String, Long> parsed = new LinkedHashMap<>();
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            int separator = entry.indexOf('=');
            if (separator <= 0 || separator == entry.length() - 1) {
                continue;
            }
            String id = entry.substring(0, separator).trim();
            try {
                long amount = Long.parseLong(entry.substring(separator + 1).trim());
                if (!id.isEmpty() && amount > 0L) {
                    parsed.put(id, amount);
                }
            } catch (NumberFormatException ignored) {
                // Malformed amount - the entry simply does not apply.
            }
        }
        return parsed;
    }

    /**
     * The purse for one tournament: the configured amount when the id is
     * known, otherwise stars x per-star (the approved fallback for
     * tournaments this pack has never heard of).
     *
     * @param configured the parsed config map
     * @param perStar    the fallback purse per difficulty star
     * @param id         the tournament id
     * @param stars      its difficulty stars (>= 0)
     * @return the purse in zeni; 0 when nothing applies
     */
    public static long amountFor(Map<String, Long> configured, long perStar,
            String id, int stars) {
        if (id == null) {
            return 0L;
        }
        Long explicit = configured.get(id);
        if (explicit != null) {
            return explicit;
        }
        return Math.max(0, stars) * Math.max(0L, perStar);
    }

    /**
     * Pays a purse to the champion as decomposed coin stacks of the
     * venue's ladder.
     *
     * @param player    the crowned player; null or a non-positive amount
     *                  pays nothing
     * @param amount    the purse in zeni
     * @param dimension the venue's dimension (the ladder decision)
     */
    public static void pay(Player player, long amount,
            ResourceKey<Level> dimension) {
        if (player == null || amount <= 0L || dimension == null) {
            return;
        }
        String chain = CurrencyMatrix.chainFor(dimension.location().toString(),
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled(),
                ServerConfig.zeniDrops());
        for (CoinMap.Plan plan : DropCurrency.decompose(amount, chain)) {
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM
                    .getOptional(net.minecraft.resources.ResourceLocation.parse(plan.itemId()))
                    .orElse(null);
            if (item != null) {
                ItemHandlerHelper.giveItemToPlayer(player,
                        new net.minecraft.world.item.ItemStack(item, plan.count()));
            }
        }
    }

    /**
     * The gold prize message both payout paths send the champion - the
     * formatted amount in the venue's ladder.
     *
     * @param player    the crowned player
     * @param amount    the purse in zeni
     * @param dimension the venue's dimension
     */
    public static void announce(Player player, long amount,
            ResourceKey<Level> dimension) {
        if (player == null || amount <= 0L || dimension == null) {
            return;
        }
        String chain = CurrencyMatrix.chainFor(dimension.location().toString(),
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled(),
                ServerConfig.zeniDrops());
        String name = MoneyDisplay.nameForChain(chain);
        if (name != null) {
            player.sendSystemMessage(Component
                    .translatable("dragonminez_lightmans.tournament.prize",
                            MoneyDisplay.format(name, amount))
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}
