package org.bitwisemadness.dragonminezlightmans.payment;

import com.mojang.logging.LogUtils;
import io.github.lightman314.lightmanscurrency.api.money.MoneyAPI;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyView;
import io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue;
import io.github.lightman314.lightmanscurrency.api.money.value.holder.IMoneyHolder;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;
import org.slf4j.Logger;

/**
 * Paying DragonMine Z's TP prices in Zeni (issue #80). Owner rulings:
 * Zeni is a global server mode beside stock TP - never a per-player
 * choice - the shipped default is {@link #MODE_ZENI}, the price is the
 * stock TP cost times {@code zeniPerTp} (default 10 Zeni per TP), and
 * the money comes from the buyer's wallet coins only, never the bank.
 *
 * <p>Only the currency changes: DMZ's stock gates - form lock,
 * nearby-master offer, race allowlist, quest-locked {@code -1} rows,
 * free {@code 0} rows - hold in both modes, and {@link #MODE_TP} calls
 * every stock path through untouched. The wallet side rides Lightman's
 * public money API: {@code GetPlayersMoneyHandler} resolves to the coin
 * type's player handler, which reads the equipped wallet, and
 * {@code extractMoney} with the simulation flag tells affordability
 * without moving a coin.</p>
 *
 * <p>The third mode, {@link #MODE_MATERIAL} (issue #82), leaves the
 * wallet entirely and is implemented in {@link MaterialPayment}: skill
 * prices come from cultivation's datapack rows, forms cost nothing, and
 * technique creation spends realm progress plus ki. This class keeps
 * the zeni arithmetic and the mode vocabulary for all three.</p>
 */
public final class ZeniPayment {

    /** Payment mode: every purchase costs DMZ's stock training points. */
    public static final String MODE_TP = "tp";

    /** Payment mode: TP prices charge as this mod's Zeni from the wallet. */
    public static final String MODE_ZENI = "zeni";

    /**
     * Payment mode: skill purchases charge cultivation's datapack-priced
     * materials, forms charge nothing, and technique creation spends
     * realm progress plus ki (issue #82; cultivation rulings: WP4-C,
     * cultivation#38, cultivation#1 C2).
     */
    public static final String MODE_MATERIAL = "material";

    /** The three modes the config accepts (issues #80 and #82). */
    public static final List<String> MODES =
            List.of(MODE_ZENI, MODE_TP, MODE_MATERIAL);

    private static final Logger LOGGER = LogUtils.getLogger();

    private ZeniPayment() {
    }

    /** Whether purchases charge Zeni right now (live read, default zeni). */
    public static boolean zeniMode() {
        return MODE_ZENI.equals(ServerConfig.skillPaymentMode());
    }

    /** Whether purchases charge cultivation's materials right now (issue #82). */
    public static boolean materialMode() {
        return MODE_MATERIAL.equals(ServerConfig.skillPaymentMode());
    }

    /** Whether purchases keep DragonMine Z's stock training points (issue #80). */
    public static boolean tpMode() {
        return MODE_TP.equals(ServerConfig.skillPaymentMode());
    }

    /**
     * The Zeni price of a stock TP cost at a given rate - the pure half
     * of the owner's ruling ({@code cost_zeni = cost_tp * zeniPerTp}).
     * Non-positive costs - free rows and the {@code -1} quest-locked
     * sentinel - price at zero so they can never move money.
     *
     * @param tpCost the stock TP cost
     * @param zeniPerTp Zeni charged per TP
     * @return the price in Zeni core units
     */
    public static long priceFor(int tpCost, int zeniPerTp) {
        if (tpCost <= 0) {
            return 0L;
        }
        return Math.round(tpCost * (double) zeniPerTp);
    }

    /** The Zeni price of a captured TP cost at the configured rate. */
    public static long price(int tpCost) {
        return priceFor(tpCost, ServerConfig.zeniPerTp());
    }

    /**
     * Whether the buyer's wallet covers the price. This is the stock
     * balance check in zeni mode: a simulation extraction (LC's second
     * flag set) moves no coins, so it can run before the grant and
     * still deny. Anything the wallet cannot cover - no wallet, no
     * Zeni, chain not loaded - is a deny, never a free grant.
     *
     * @param player the buyer
     * @param zeni the price in Zeni core units
     * @return true when the full price can be taken
     */
    public static boolean canAfford(Player player, long zeni) {
        if (zeni <= 0) {
            return true;
        }
        MoneyValue price = priceValue(zeni);
        if (price == null) {
            return false;
        }
        return wallet(player).extractMoney(price, true).isEmpty();
    }

    /**
     * Takes the price from the buyer's wallet at the stock charge
     * point. The balance check simulated the same extraction on this
     * same server thread a moment earlier, so a shortfall here means
     * the wallet changed under us - fail closed and log loudly rather
     * than let the purchase grant for free.
     *
     * @param player the buyer
     * @param zeni the price in Zeni core units
     * @return true when the full price was taken (or nothing was due)
     */
    public static boolean charge(Player player, long zeni) {
        if (zeni <= 0) {
            return true;
        }
        MoneyValue price = priceValue(zeni);
        if (price == null) {
            LOGGER.error("Zeni chain unavailable: refusing a {} Zeni charge",
                    zeni);
            return false;
        }
        MoneyValue leftover = wallet(player).extractMoney(price, false);
        if (!leftover.isEmpty()) {
            LOGGER.error("Zeni charge shortfall after a passing "
                    + "affordability check: {} Zeni still due", zeni);
            return false;
        }
        return true;
    }

    /**
     * The buyer's wallet Zeni expressed in TP units. Every stock client
     * affordability read compares training points against a TP cost, so
     * dividing the wallet by the rate makes those comparisons answer
     * "could this wallet pay the Zeni price?" with no other client
     * change - and a wallet holding nothing denies exactly like stock
     * TP zero. Client menus only; the server never reads this.
     *
     * @param player the local player
     * @return wallet Zeni divided by the configured rate
     */
    public static double walletInTpUnits(Player player) {
        MoneyView view = wallet(player).getStoredMoney();
        long zeni = 0L;
        for (MoneyValue value : view.allValues()) {
            if (value instanceof CoinValue coin && CurrencyChainSpec.ZENI_CHAIN
                    .equals(coin.getChain())) {
                zeni += value.getCoreValue();
            }
        }
        return zeni / (double) ServerConfig.zeniPerTp();
    }

    /**
     * The buyer's money handler: for this mod's coin chains Lightman's
     * player handler resolves to the equipped wallet, so a payment can
     * only ever spend coins the player is carrying - no bank, no ATM.
     *
     * @param player the buyer
     * @return their wallet money handler
     */
    private static IMoneyHolder wallet(Player player) {
        return MoneyAPI.getApi().GetPlayersMoneyHandler(player);
    }

    /**
     * The price as Lightman's money, or {@code null} when the Zeni
     * chain has not loaded - the callers treat null as a deny, so a
     * config or datapack fault can never make a purchase free.
     *
     * @param zeni the price in Zeni core units
     * @return the price value, or null when it cannot be built
     */
    private static MoneyValue priceValue(long zeni) {
        try {
            MoneyValue price =
                    CoinValue.fromNumber(CurrencyChainSpec.ZENI_CHAIN, zeni);
            if (price == null || price.isEmpty() || price.isInvalid()) {
                return null;
            }
            return price;
        } catch (RuntimeException e) {
            LOGGER.error("Zeni chain unavailable for a {} Zeni price",
                    zeni, e);
            return null;
        }
    }
}
