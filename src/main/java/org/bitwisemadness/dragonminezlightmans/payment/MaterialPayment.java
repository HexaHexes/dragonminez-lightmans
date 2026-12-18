package org.bitwisemadness.dragonminezlightmans.payment;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.stats.StatsData;
import com.mojang.logging.LogUtils;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.client.PriceCache;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.creation.CreationCosts;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;
import org.slf4j.Logger;

/**
 * Material payment mode (issue #82): skill purchases charge the item
 * rows cultivation's datapack prices ({@link TeachingCosts}), form
 * purchases charge nothing at all (cultivation#38: "no TP, no
 * items"), and technique creation spends realm progress plus ki
 * (cultivation#1 C2). The mode switch is the server config's third
 * {@code skillPaymentMode} value; the prices themselves stay 100%
 * datapack-driven on cultivation's side, so packs retune in one place.
 *
 * <p>Cultivation is an optional dependency reached only through its
 * published API: {@link #available()} probes the exact entry points
 * this mod calls (classes plus methods, once, cached) and every
 * material path consults it before touching a cultivation type - so a
 * pack running material mode without a compatible cultivation denies
 * purchases with one error log instead of crashing a server thread or
 * granting for free. Forms stay free in that state because the canon
 * price for them is "nothing" and needs no price source. Cultivation's
 * own {@link CultivationConfig#enabled()} switch is honoured for
 * creation: disabled cultivation falls back to stock behaviour exactly
 * as its own mixins do.</p>
 *
 * <p>The server charge rides {@link TeachingCosts#tryPay} - their
 * check, their inventory removal, their deny messages - and the
 * creation denial rides their canonical message keys, so a dual pack
 * hears the same words a cultivation-only pack hears. Client reads
 * ride {@link PriceCache}, the rows the server syncs. Nothing in this
 * class moves money, and nothing in it invents a price.</p>
 */
public final class MaterialPayment {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Whether every cultivation entry point this mode calls exists. */
    private static final boolean AVAILABLE = probe();

    /** One error log per run when material mode has no price source. */
    private static volatile boolean unavailableLogged;

    private MaterialPayment() {
    }

    /**
     * Whether a compatible cultivation is on the classpath. Probed
     * reflectively so the answer costs nothing when it is not, and so
     * the probe itself can never throw: absent classes and absent
     * methods both read as "unavailable".
     *
     * @return true when every entry point below resolves
     */
    public static boolean available() {
        return AVAILABLE;
    }

    /**
     * Logs the material-mode-without-cultivation fault once, then goes
     * quiet - the denial itself is the caller's business, this only
     * makes sure the reason reaches the log.
     */
    public static void denyUnavailable() {
        if (!unavailableLogged) {
            unavailableLogged = true;
            LOGGER.error("skillPaymentMode is material but dragonminez_cultivation's"
                    + " payment API is missing - material purchases are denied until"
                    + " the pack installs a compatible cultivation build");
        }
    }

    /**
     * Whether cultivation's own creation switch is on. Call only after
     * {@link #available()} - the config class is cultivation's, so this
     * method is unsafe to reach for when the probe failed.
     *
     * @return true while cultivation's payment features are enabled
     */
    public static boolean creationEnabled() {
        return CultivationConfig.enabled();
    }

    /**
     * Whether this skill id is a form. Form purchases are free in
     * material mode (cultivation#38), and the test reads DMZ's live
     * form list - the same config the stock client screens read - so it
     * costs nothing to answer and works with or without cultivation.
     *
     * @param skillId the skill being bought
     * @return true when DMZ's config lists it as a form skill
     */
    public static boolean isFormSkill(String skillId) {
        return skillId != null && ConfigManager.getSkillsConfig().getFormSkills()
                .contains(skillId.toLowerCase(Locale.ROOT));
    }

    /**
     * Charges the teaching price for one skill through cultivation's
     * own gate: their availability check, their deny message, their
     * inventory removal. The caller has already passed the balance
     * simulation, so a false here means the inventory changed under us
     * - the purchase is denied, never granted.
     *
     * @param player the buyer
     * @param skillId the skill being taught (lowercase)
     * @return true when the row was paid (or was free)
     */
    public static boolean tryPaySkill(Player player, String skillId) {
        if (!AVAILABLE) {
            denyUnavailable();
            return false;
        }
        return TeachingCosts.tryPay(player, skillId);
    }

    /**
     * Whether the buyer can cover a creation price, without spending
     * anything: realm progress on the price's track first, then ki or
     * hp - both affordances before either is spent, exactly as
     * cultivation's own gate reads them, with cultivation's canonical
     * deny messages so the dual pack matches a cultivation-only pack.
     *
     * @param buyer the creator
     * @param stats the creator's stats (ki side of the price)
     * @param type the draft's technique type key
     * @return true when both affordances hold
     */
    public static boolean canPayCreation(ServerPlayer buyer, StatsData stats,
                                         String type) {
        if (!AVAILABLE) {
            denyUnavailable();
            return false;
        }
        return covered(buyer, stats, type, true);
    }

    /**
     * Pays a creation price the balance check just approved: both
     * affordances are re-read first and silently (a denial changes
     * nothing and says nothing twice), then realm progress and the
     * resource are spent. Called at {@code removeTrainingPoints} -
     * this packet's charge point - with the same server thread the
     * peek ran on, so a false here means the world moved under us and
     * is logged loudly rather than leaving a creation half-paid.
     *
     * @param buyer the creator
     * @param stats the creator's stats (ki side of the price)
     * @param type the draft's technique type key
     * @return true when the price was paid in full
     */
    public static boolean payCreation(ServerPlayer buyer, StatsData stats,
                                      String type) {
        if (!covered(buyer, stats, type, false)) {
            LOGGER.error("Creation price for {} failed at the charge after a"
                    + " passing balance check - creation denied", type);
            return false;
        }
        CreationCosts.CreationCost cost =
                CreationCosts.INSTANCE.costFor(type).orElse(null);
        CultivationData cultivation = cultivationOf(buyer);
        if (cost == null || cultivation == null) {
            return false;
        }
        cultivation.spendProgress(cost.track(), cost.progress());
        String resource = cost.resource().toLowerCase(Locale.ROOT);
        if ("hp".equals(resource)) {
            // Floored at 1: your own creation cost never kills you.
            buyer.setHealth(Math.max(1.0F,
                    buyer.getHealth() - (float) cost.amount()));
        } else {
            stats.getResources().removeEnergy((float) cost.amount());
        }
        return true;
    }

    /**
     * Whether the buyer's inventory covers the synced teaching row -
     * the master shop's client half of the balance check. Forms pass
     * free before any lookup (canon needs no price source), a missing
     * row (pre-sync) reads as affordable because the server enforces,
     * and a failed probe denies so a button can never promise a
     * purchase the server will refuse for lack of a price source.
     *
     * @param buyer the local player
     * @param skillId the skill on the button
     * @return true when the inventory holds the row's item and count
     */
    public static boolean canAffordSkill(Player buyer, String skillId) {
        if (isFormSkill(skillId)) {
            return true;
        }
        if (!AVAILABLE || buyer == null) {
            return false;
        }
        PriceCache.TeachingPrice price = PriceCache.teachingFor(skillId);
        if (price == null || price.count() <= 0) {
            return true;
        }
        Item item = itemOf(price.item());
        if (item == null || item == Items.AIR) {
            // An unregistered row item is a datapack fault: the server
            // denies the same purchase, so the button greys with it.
            return false;
        }
        return hasEnough(buyer.getInventory().countItem(item), price.count());
    }

    /**
     * The master shop's material cost line, or null when this mode
     * cannot price the row - the caller keeps the stock line then, so
     * an unsynced or unpriceable skill never renders a blank.
     *
     * @param skillId the skill on screen
     * @return "1x Nether Star" style text, or null for the stock line
     */
    public static String priceLine(String skillId) {
        if (!AVAILABLE || skillId == null) {
            return null;
        }
        PriceCache.TeachingPrice price = PriceCache.teachingFor(skillId);
        if (price == null || price.count() <= 0) {
            return null;
        }
        Item item = itemOf(price.item());
        String name = item == null || item == Items.AIR
                ? price.item() : item.getDescription().getString();
        return priceLine(price.count(), name);
    }

    /**
     * The cost-line text for a paid row - the pure half of the
     * display, kept formatting-only so the junit suite can pin it
     * without Minecraft on the classpath.
     *
     * @param count how many of the item the row costs
     * @param name the item's display name
     * @return the rendered line
     */
    static String priceLine(int count, String name) {
        return count + "x " + name;
    }

    /**
     * The inventory comparison behind the afford check - the other
     * pure half: a free row (need at or below zero) is always covered,
     * an exact count passes, one short denies.
     *
     * @param have how many the buyer holds
     * @param need how many the row charges
     * @return true when the inventory covers the row
     */
    static boolean hasEnough(int have, int need) {
        return need <= 0 || have >= need;
    }

    /**
     * Both creation affordances, read without spending: realm progress
     * first, then ki or hp. {@code speak} adds cultivation's canonical
     * deny messages (the balance check) and stays silent for the
     * charge's re-check, so a player never hears the same refusal
     * twice.
     *
     * @param buyer the creator
     * @param stats the creator's stats (ki side of the price)
     * @param type the draft's technique type key
     * @param speak whether to send the deny messages
     * @return true when both affordances hold
     */
    private static boolean covered(ServerPlayer buyer, StatsData stats,
                                   String type, boolean speak) {
        CreationCosts.CreationCost cost =
                CreationCosts.INSTANCE.costFor(type).orElse(null);
        CultivationData cultivation = cultivationOf(buyer);
        if (cost == null) {
            if (speak) {
                deny(buyer, "message.dragonminez_cultivation.creation.unavailable");
                LOGGER.error("No valid creation price for type {} - creation denied",
                        type);
            }
            return false;
        }
        if (cultivation == null) {
            return false;
        }
        if (cultivation.layerProgress(cost.track()) < cost.progress()) {
            if (speak) {
                deny(buyer, "message.dragonminez_cultivation.creation.no_cultivation",
                        Component.translatable(cost.track().labelKey()));
            }
            return false;
        }
        String resource = cost.resource().toLowerCase(Locale.ROOT);
        if (currentResource(buyer, stats, resource) < cost.amount()) {
            if (speak) {
                deny(buyer, "message.dragonminez_cultivation.creation.no_resource",
                        resource);
            }
            return false;
        }
        return true;
    }

    /** Sends one of cultivation's canonical creation deny messages. */
    private static void deny(ServerPlayer buyer, String key, Object... args) {
        if (buyer != null) {
            buyer.sendSystemMessage(Component.translatable(key, args));
        }
    }

    /** The buyer's cultivation capability, or null when absent. */
    private static CultivationData cultivationOf(Player buyer) {
        return buyer.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
    }

    /** The price's resource side: ki (energy) or hp, as DMZ reads it. */
    private static float currentResource(Player buyer, StatsData stats,
                                         String resource) {
        return "hp".equals(resource)
                ? buyer.getHealth() : stats.getResources().getCurrentEnergy();
    }

    /** The registered item for a row's id, or null when unparseable. */
    private static Item itemOf(String itemId) {
        ResourceLocation key = ResourceLocation.tryParse(itemId);
        return key == null ? null : ForgeRegistries.ITEMS.getValue(key);
    }

    /**
     * Resolves every cultivation entry point this class calls, once:
     * method presence too, not just class presence, so an older
     * cultivation missing {@code costFor} reads as unavailable and
     * fails closed instead of throwing at the first purchase. Linkage
     * errors are caught deliberately - in a pure JVM (the junit suite)
     * none of these classes exist at all, which is exactly the
     * "unavailable" answer.
     *
     * @return true when the whole API surface resolves
     */
    private static boolean probe() {
        try {
            TeachingCosts.class.getMethod("tryPay", Player.class, String.class);
            TeachingCosts.class.getMethod("costFor", String.class);
            CreationCosts.class.getMethod("costFor", String.class);
            CultivationData.class.getMethod("layerProgress", Track.class);
            CultivationData.class.getMethod("spendProgress", Track.class,
                    double.class);
            PriceCache.class.getMethod("teachingFor", String.class);
            PriceCache.class.getMethod("creationFor", String.class);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }
}
