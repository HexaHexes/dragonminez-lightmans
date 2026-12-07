package org.bitwisemadness.dragonminezlightmans.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.coin.CoinEntry;
import io.github.lightman314.lightmanscurrency.common.loot.LootManager;
import io.github.lightman314.lightmanscurrency.common.loot.tiers.EntityPoolLevel;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;
import org.bitwisemadness.dragonminezlightmans.loot.CoinDropRewrite;
import org.bitwisemadness.dragonminezlightmans.loot.DropTags;

/**
 * Issue #3: humanoid-only coin drops with the region and Frieza currency
 * rules. One test proves the shipped data end to end - every tag id
 * resolves in the registry, the seeded roster reaches Lightman's tier
 * lookup, the gate's vanilla rulings hold - and three drive real kills
 * through the shipped mixins: a humanoid pays, a slime stays silent while
 * the gate is on and pays with it off, and a Frieza soldier in the
 * Overworld pays Pol only. The Namek split is a direct rewrite call, so
 * its exact denominations assert without a loot roll - as does issue #47's
 * tier floor, where a roll that produced nothing must still pay.
 *
 * <p>Lightman's loot pools roll on chance (75% per tier), so "pays"
 * assertions retry bounded kills; "silent" assertions are deterministic -
 * the gate cancels before any roll. Coin discovery snapshots item entity
 * UUIDs around each kill: gametest bodies run synchronously on the server
 * thread, so the only new items after a kill are that kill's drops, at the
 * exact block position where it died.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CoinDropGameTests {

    private static final String HUMANOID_TAG =
            "/data/dragonminez_lightmans/tags/entity_types/coin_drop_humanoids.json";
    private static final String FRIEZA_TAG =
            "/data/dragonminez_lightmans/tags/entity_types/frieza_forces.json";
    private static final String ZENI_NAMESPACE = "lightmanscurrency";
    private static final String OUR_NAMESPACE = "dragonminez_lightmans";
    private static final String POL_PREFIX = "dragonminez_lightmans:pol_";
    private static final int MAX_KILLS = 20;
    private static final double SCAN_RADIUS = 5.0;
    private static final BlockPos KILL_SPOT = new BlockPos(4, 1, 4);

    private CoinDropGameTests() {
    }

    /** The shipped tags resolve, the roster seeds, the gate rulings hold. */
    @GameTest(template = "empty")
    public static void seed_and_tags_resolve(GameTestHelper helper) {
        List<String> humanoidIds;
        List<String> friezaIds;
        try {
            humanoidIds = tagIds(HUMANOID_TAG);
            friezaIds = tagIds(FRIEZA_TAG);
        } catch (IOException e) {
            helper.fail("could not read the shipped tags: " + e.getMessage());
            return;
        }
        for (String id : humanoidIds) {
            if (ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id)) == null) {
                helper.fail("humanoid tag references an unregistered entity type: " + id);
                return;
            }
        }
        for (String id : friezaIds) {
            if (ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id)) == null) {
                helper.fail("frieza tag references an unregistered entity type: " + id);
                return;
            }
        }
        if (LootManager.GetEntityPoolLevel(EntityType.ZOMBIE) != EntityPoolLevel.T2) {
            helper.fail("Lightman's stock droplist did not load (zombie is not T2)");
            return;
        }
        ResourceLocation soldierId = new ResourceLocation("dragonminez", "saga_friezasoldier01");
        EntityType<?> soldier = ForgeRegistries.ENTITY_TYPES.getValue(soldierId);
        if (soldier == null) {
            helper.fail("entity type not registered: " + soldierId);
            return;
        }
        EntityPoolLevel seeded = LootManager.GetEntityPoolLevel(soldier);
        if (seeded != EntityPoolLevel.T2) {
            helper.fail("the seeded roster did not reach Lightman's tier lookup: " + seeded);
            return;
        }
        if (!EntityType.ZOMBIE.is(DropTags.HUMANOID_DROPS)) {
            helper.fail("zombies must stay in the humanoid gate");
            return;
        }
        if (EntityType.SLIME.is(DropTags.HUMANOID_DROPS)) {
            helper.fail("slimes must be outside the humanoid gate");
            return;
        }
        if (EntityType.ENDER_DRAGON.is(DropTags.HUMANOID_DROPS)) {
            helper.fail("the ender dragon must be outside the humanoid gate");
            return;
        }
        if (!soldier.is(DropTags.FRIEZA_FORCES)) {
            helper.fail("Frieza soldiers must be in the frieza_forces tag");
            return;
        }
        helper.succeed();
    }

    /** The gate: a zombie pays, a slime is silent, off = stock behaviour. */
    @GameTest(template = "empty")
    public static void humanoid_gate_filters_and_toggles(GameTestHelper helper) {
        ServerConfig.ZENI_DROPS.set(false);
        try {
            ServerConfig.HUMANOID_DROPS_ONLY.set(true);
            if (!killPays(helper, EntityType.ZOMBIE)) {
                helper.fail("a zombie paid nothing with the gate on");
                return;
            }
            Set<UUID> beforeSilentKill = itemIds(helper);
            kill(helper, EntityType.SLIME);
            if (!newCoins(helper, beforeSilentKill).isEmpty()) {
                helper.fail("a slime dropped coins with the gate on");
                return;
            }
            ServerConfig.HUMANOID_DROPS_ONLY.set(false);
            if (!killPays(helper, EntityType.SLIME)) {
                helper.fail("a slime paid nothing with the gate off");
                return;
            }
            helper.succeed();
        } finally {
            ServerConfig.HUMANOID_DROPS_ONLY.set(true);
        }
    }

    /** A Frieza soldier in the Overworld pays Pol coins, never Zeni. */
    @GameTest(template = "empty")
    public static void frieza_overworld_pays_pol(GameTestHelper helper) {
        ServerConfig.ZENI_DROPS.set(false);
        try {
            ServerConfig.HUMANOID_DROPS_ONLY.set(true);
            ServerConfig.DOKURO_ENABLED.set(true);
            ServerConfig.POL_ENABLED.set(true);
            ResourceLocation id = new ResourceLocation("dragonminez", "saga_friezasoldier01");
            EntityType<?> soldier = ForgeRegistries.ENTITY_TYPES.getValue(id);
            if (soldier == null) {
                helper.fail("entity type not registered: " + id);
                return;
            }
            List<ItemStack> core = List.of();
            for (int attempt = 0; attempt < MAX_KILLS && core.isEmpty(); attempt++) {
                Set<UUID> before = itemIds(helper);
                kill(helper, soldier);
                core = coreCoins(newCoins(helper, before));
            }
            if (core.isEmpty()) {
                helper.fail("a Frieza soldier paid nothing in the Overworld");
                return;
            }
            for (ItemStack coin : core) {
                String itemId = BuiltInRegistries.ITEM.getKey(coin.getItem()).toString();
                if (!itemId.startsWith(POL_PREFIX)) {
                    helper.fail("Frieza Overworld kill dropped a non-Pol coin: " + itemId);
                    return;
                }
            }
            helper.succeed();
        } finally {
            ServerConfig.HUMANOID_DROPS_ONLY.set(true);
            ServerConfig.DOKURO_ENABLED.set(true);
            ServerConfig.POL_ENABLED.set(true);
        }
    }

    /** A Namek Frieza kill splits50/50 across Dokuro and Pol, exactly. */
    @GameTest(template = "empty")
    public static void frieza_namek_split_denominates_both_ladders(GameTestHelper helper) {
        ServerConfig.ZENI_DROPS.set(false);
        try {
            ServerConfig.DOKURO_ENABLED.set(true);
            ServerConfig.POL_ENABLED.set(true);
            Item ironCoin = BuiltInRegistries.ITEM
                    .getOptional(new ResourceLocation(ZENI_NAMESPACE, "coin_iron"))
                    .orElse(null);
            if (ironCoin == null) {
                helper.fail("lightmanscurrency:coin_iron is not registered");
                return;
            }
            List<ItemStack> rolled = List.of(new ItemStack(ironCoin, 5));
            List<String> expected = List.of(
                    "dragonminez_lightmans:dokuro_iron:2",
                    "dragonminez_lightmans:dokuro_copper:50",
                    "dragonminez_lightmans:pol_iron:2",
                    "dragonminez_lightmans:pol_copper:50");
            List<ItemStack> split = CoinDropRewrite.rewrite(rolled, "dragonminez:namek", true);
            if (!expected.equals(describe(split))) {
                helper.fail("expected " + expected + " but the split produced " + describe(split));
                return;
            }
            List<ItemStack> plain = List.of(new ItemStack(ironCoin, 5));
            if (CoinDropRewrite.rewrite(plain, "minecraft:overworld", false) != plain) {
                helper.fail("a Zeni kill rebuilt its drops instead of passing through");
                return;
            }

            // issue #16: the bridge stands down entirely when zeniEnabled is off
            ServerConfig.ZENI_ENABLED.set(false);
            try {
                List<ItemStack> held = List.of(new ItemStack(ironCoin, 5));
                if (CoinDropRewrite.rewrite(held, "dragonminez:namek", true) != held) {
                    helper.fail("the drop rewrite ran with zeniEnabled off");
                    return;
                }
            } finally {
                ServerConfig.ZENI_ENABLED.set(true);
            }

            // issue #16: a disabled side chain re-ladders into the kill's ladders
            ServerConfig.EMERALDS_ENABLED.set(false);
            try {
                List<ItemStack> raw = List.of(new ItemStack(Items.EMERALD, 3));
                List<String> reladdered = List.of(
                        "dragonminez_lightmans:dokuro_copper:2",
                        "dragonminez_lightmans:pol_copper:1");
                List<ItemStack> converted = CoinDropRewrite.rewrite(
                        raw, "dragonminez:namek", true);
                if (!reladdered.equals(describe(converted))) {
                    helper.fail("expected " + reladdered + " but the emeralds "
                            + "re-laddered to " + describe(converted));
                    return;
                }
                ServerConfig.EMERALDS_ENABLED.set(true);
                List<ItemStack> stock = List.of(new ItemStack(Items.EMERALD, 3));
                if (CoinDropRewrite.rewrite(stock, "dragonminez:namek", true) != stock) {
                    helper.fail("an enabled emeralds chain was rewritten");
                    return;
                }
            } finally {
                ServerConfig.EMERALDS_ENABLED.set(true);
            }

            // issue #17: a x2 Namek split pays five iron per ladder and
            // a x2 Zeni-region kill re-denominates instead of passing
            // through - the stat multiplier scales the rolled worth.
            List<String> doubled = List.of(
                    "dragonminez_lightmans:dokuro_iron:5",
                    "dragonminez_lightmans:pol_iron:5");
            if (!doubled.equals(describe(CoinDropRewrite.rewrite(
                    List.of(new ItemStack(ironCoin, 5)),
                    "dragonminez:namek", true, 2.0D)))) {
                helper.fail("a x2 multiplier did not scale the Namek split");
                return;
            }
            List<String> scaledZeni = List.of("lightmanscurrency:coin_iron:10");
            if (!scaledZeni.equals(describe(CoinDropRewrite.rewrite(
                    List.of(new ItemStack(ironCoin, 5)),
                    "minecraft:overworld", false, 2.0D)))) {
                helper.fail("a x2 multiplier did not scale the Zeni-region roll");
                return;
            }
            helper.succeed();
        } finally {
            ServerConfig.DOKURO_ENABLED.set(true);
            ServerConfig.POL_ENABLED.set(true);
        }
    }

    /**
     * Kills a freshly spawned mob as a player would. Lightman's pools need
     * a player kill (its loot context reads the killer), so the damage
     * source carries the mock player; zeroing health first keeps the kill
     * valid whatever the death path checks.
     */
    private static void kill(GameTestHelper helper, EntityType<?> type) {
        Mob mob = spawnMob(helper, type);
        mob.setHealth(0.0F);
        mob.die(helper.getLevel().damageSources().playerAttack(helper.makeMockPlayer()));
    }

    /** Kills spawned mobs until one pays - the pools roll on chance. */
    private static boolean killPays(GameTestHelper helper, EntityType<?> type) {
        for (int attempt = 0; attempt < MAX_KILLS; attempt++) {
            Set<UUID> before = itemIds(helper);
            kill(helper, type);
            if (!coreCoins(newCoins(helper, before)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static Mob spawnMob(GameTestHelper helper, EntityType<?> type) {
        return helper.spawn((EntityType<Mob>) type, KILL_SPOT);
    }

    private static Set<UUID> itemIds(GameTestHelper helper) {
        Set<UUID> ids = new HashSet<>();
        for (ItemEntity item : itemsNear(helper)) {
            ids.add(item.getUUID());
        }
        return ids;
    }

    private static List<ItemEntity> itemsNear(GameTestHelper helper) {
        // spawn() takes structure-relative coordinates, so the kill happened
        // at the absolute form of KILL_SPOT - scanning the raw block would
        // look at empty world space far from the structure.
        BlockPos spot = helper.absolutePos(KILL_SPOT);
        AABB area = new AABB(spot, spot).inflate(SCAN_RADIUS);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
    }

    /** The coin-namespace items that appeared since the snapshot. */
    private static List<ItemStack> newCoins(GameTestHelper helper, Set<UUID> before) {
        List<ItemStack> coins = new ArrayList<>();
        for (ItemEntity item : itemsNear(helper)) {
            if (before.contains(item.getUUID())) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item.getItem().getItem());
            if (id != null && (ZENI_NAMESPACE.equals(id.getNamespace())
                    || OUR_NAMESPACE.equals(id.getNamespace()))) {
                coins.add(item.getItem());
            }
        }
        return coins;
    }

    /**
     * Only standard-chain core coins prove the rewrite - chocolate, antiques,
     * side and event chains pass through untouched, so they say nothing.
     * This pack's own Dokuro and Pol ladders count as core too: they are
     * precisely what a Frieza kill's drops become.
     */
    private static List<ItemStack> coreCoins(List<ItemStack> coins) {
        List<ItemStack> core = new ArrayList<>();
        for (ItemStack coin : coins) {
            ChainData chain = CoinAPI.getApi().ChainDataOfCoin(coin);
            if (chain == null || chain.isEvent || !isCoreChain(chain.chain)) {
                continue;
            }
            CoinEntry entry = chain.findEntry(coin.getItem());
            if (entry != null && !entry.isSideChain()) {
                core.add(coin);
            }
        }
        return core;
    }

    private static boolean isCoreChain(String chainId) {
        return "main".equals(chainId) || CurrencyChainSpec.CHAINS.contains(chainId);
    }

    private static List<String> describe(List<ItemStack> stacks) {
        List<String> parts = new ArrayList<>();
        for (ItemStack stack : stacks) {
            parts.add(BuiltInRegistries.ITEM.getKey(stack.getItem()) + ":" + stack.getCount());
        }
        return parts;
    }

    private static List<String> tagIds(String resource) throws IOException {
        try (InputStream stream = CoinDropGameTests.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IOException("missing classpath resource " + resource);
            }
            String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            JsonArray values = JsonParser.parseString(text).getAsJsonObject().getAsJsonArray("values");
            List<String> ids = new ArrayList<>();
            values.forEach(value -> ids.add(value.getAsString()));
            return ids;
        }
    }

    /** Issue #39 workstream 3b: suppressed side chains leave the funnel. */
    @GameTest(template = "empty")
    public static void side_chain_suppression_filters_the_funnel(
            GameTestHelper helper) {
        ServerConfig.SUPPRESS_CHOCOLATE_DROPS.set(true);
        ServerConfig.SUPPRESS_ANTIQUE_DROPS.set(true);
        ServerConfig.ZENI_ENABLED.set(true);
        ServerConfig.ZENI_DROPS.set(false);
        try {
            ItemStack chocolate = stack("lightmanscurrency:coin_chocolate_copper");
            ItemStack antique = stack("lightmanscurrency:coin_ancient");
            ItemStack main = stack("lightmanscurrency:coin_iron");
            if (chocolate.isEmpty() || antique.isEmpty() || main.isEmpty()) {
                helper.fail("test coins are not registered");
                return;
            }

            List<ItemStack> kept = CoinDropRewrite.rewrite(
                    List.of(chocolate, antique, main),
                    "minecraft:overworld", false);
            if (kept.size() != 1 || !is(kept.get(0), "lightmanscurrency:coin_iron")) {
                helper.fail("suppression must drop only the side chains, found "
                        + describe(kept));
                return;
            }

            ServerConfig.SUPPRESS_CHOCOLATE_DROPS.set(false);
            ServerConfig.SUPPRESS_ANTIQUE_DROPS.set(false);
            List<ItemStack> stock = CoinDropRewrite.rewrite(
                    List.of(chocolate, antique, main),
                    "minecraft:overworld", false);
            if (stock.size() != 3) {
                helper.fail("with both switches off every stack passes, found "
                        + describe(stock));
                return;
            }
            helper.succeed();
        } finally {
            // Restore the shipped defaults: chocolate suppressed (on, #51),
            // antique stock (off).
            ServerConfig.SUPPRESS_CHOCOLATE_DROPS.set(true);
            ServerConfig.SUPPRESS_ANTIQUE_DROPS.set(false);
            ServerConfig.ZENI_DROPS.set(true);
        }
    }

    /** Issue #47: a roll that paid nothing still pays the kill's tier floor. */
    @GameTest(template = "empty")
    public static void empty_roll_still_pays_the_tier_floor(GameTestHelper helper) {
        ServerConfig.ZENI_ENABLED.set(true);
        ServerConfig.ZENI_DROPS.set(true);
        ServerConfig.DOKURO_ENABLED.set(true);
        ServerConfig.POL_ENABLED.set(true);
        Mob soldier = null;
        try {
            ResourceLocation id = new ResourceLocation("dragonminez", "saga_friezasoldier01");
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
            if (type == null) {
                helper.fail("entity type not registered: " + id);
                return;
            }
            soldier = spawnMob(helper, type);
            List<ItemStack> floor = CoinDropRewrite.rewrite(List.of(), soldier);
            if (floor.isEmpty()) {
                helper.fail("an empty roll paid nothing at all");
                return;
            }
            boolean paid = false;
            for (ItemStack coin : floor) {
                if (BuiltInRegistries.ITEM.getKey(coin.getItem()).toString()
                        .startsWith(POL_PREFIX)) {
                    paid = true;
                }
            }
            if (!paid) {
                helper.fail("the tier floor did not pay Pol: " + describe(floor));
                return;
            }
            helper.succeed();
        } finally {
            if (soldier != null) {
                soldier.discard();
            }
            ServerConfig.ZENI_ENABLED.set(true);
            ServerConfig.ZENI_DROPS.set(true);
            ServerConfig.DOKURO_ENABLED.set(true);
            ServerConfig.POL_ENABLED.set(true);
        }
    }

    private static ItemStack stack(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static boolean is(ItemStack stack, String id) {
        return id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())
                .toString());
    }

}
