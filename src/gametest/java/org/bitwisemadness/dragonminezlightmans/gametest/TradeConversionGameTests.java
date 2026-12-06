package org.bitwisemadness.dragonminezlightmans.gametest;

import com.dragonminez.common.init.CapsuleCorpMapTrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.economy.CoinMap;

/**
 * Issue #1 and #20: DMZ and DMZ Sparking trades pay in coins at the
 * merchant's spread. Two of these drive the real builders through the
 * shipped mixins (the Capsule Corp map trade and a spawned Namek trader,
 * whose offers must come back with no raw emerald anywhere), and two pin
 * the conversion itself - the dimension matrix, the currency toggles, the
 * block rule split across both cost slots, NBT preservation and the
 * pass-through identity - deterministically, without leaning on a
 * merchant's roll.
 *
 * <p>The Demon World and Sparking construction paths need full merchant
 * lifecycles (bug-trader rolls, a {@code SaiyanResident} with life data) and
 * are covered by the issue's manual test plan; their mixins still apply at
 * class load, where {@code required = true} fails loudly.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TradeConversionGameTests {

    private TradeConversionGameTests() {
    }

    /** Capsule Corp (Overworld) pays Zeni: 3 emeralds at 800 = 24 iron. */
    @GameTest(template = "empty")
    public static void capsule_corp_offer_pays_zeni(GameTestHelper helper) {
        ServerConfig.ZENI_TRADES.set(false);
        CapsuleCorpMapTrade trade = new CapsuleCorpMapTrade(
                new ItemStack(Items.EMERALD, 3),
                ItemStack.EMPTY,
                ResourceKey.create(Registries.STRUCTURE,
                        new ResourceLocation("minecraft", "village_plains")),
                "Test Village",
                MapDecoration.Type.RED_X,
                8,
                40);
        Entity trader = helper.spawn(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        MerchantOffer offer = trade.getOffer(trader, RandomSource.create());
        if (offer == null) {
            helper.fail("Capsule Corp trade built no offer");
            return;
        }
        expectCoin(helper, offer.getBaseCostA(), "lightmanscurrency:coin_iron", 24);
        if (!offer.getCostB().isEmpty()) {
            helper.fail("the free companion slot was filled: " + offer.getCostB());
            return;
        }
        if (offer.getResult().getItem() == Items.EMERALD
                || offer.getResult().getItem() == Items.EMERALD_BLOCK) {
            helper.fail("map result was converted: " + offer.getResult());
            return;
        }
        helper.succeed();
    }

    /** A spawned Namek trader's offers contain no raw emerald (mixin wiring). */
    @GameTest(template = "empty")
    public static void namek_trader_offers_convert(GameTestHelper helper) {
        ServerConfig.ZENI_TRADES.set(false);
        ResourceLocation id = new ResourceLocation("dragonminez", "namek_trader");
        EntityType<?> registered = ForgeRegistries.ENTITY_TYPES.getValue(id);
        if (registered == null) {
            helper.fail("entity type not registered: " + id);
            return;
        }
        Entity spawned = spawn(helper, registered, new BlockPos(3, 1, 3));
        if (!(spawned instanceof AbstractVillager villager)) {
            helper.fail("namek trader is not a villager: " + spawned.getClass());
            return;
        }
        MerchantOffers offers = villager.getOffers();
        if (offers.isEmpty()) {
            helper.fail("Namek trader built no trades");
            return;
        }
        for (MerchantOffer offer : offers) {
            if (containsEmerald(offer)) {
                helper.fail("raw emerald survived conversion: " + offer);
                return;
            }
        }
        helper.succeed();
    }

    /** The matrix, the toggles, the block rule and NBT, on real offers. */
    @GameTest(template = "empty")
    public static void conversion_matrix_and_toggles(GameTestHelper helper) {
        ServerConfig.ZENI_TRADES.set(false);
        try {
            ServerConfig.DOKURO_ENABLED.set(true);
            ServerConfig.POL_ENABLED.set(true);

            ItemStack tagged = new ItemStack(Items.EMERALD, 3);
            tagged.getOrCreateTag().putString("conversion_test", "kept");
            // Plain unpriced result: the matrix asserts dimensions, toggles,
            // NBT and state - issue #28 prices the goods, so a diamond here
            // would drag the 25,000 override into every expectation.
            MerchantOffer source = new MerchantOffer(tagged, ItemStack.EMPTY,
                    new ItemStack(Items.IRON_INGOT), 2, 5, 3, 0.05F, 1);
            source.setSpecialPriceDiff(7);

            MerchantOffer dokuro = CoinMap.convert(source, dimension("dragonminez", "namek"));
            expectCoin(helper, dokuro.getBaseCostA(), "dragonminez_lightmans:dokuro_iron", 24);
            if (dokuro.getBaseCostA().getTag() == null
                    || !"kept".equals(dokuro.getBaseCostA().getTag().getString("conversion_test"))) {
                helper.fail("NBT was dropped in conversion");
                return;
            }
            if (dokuro.getResult().getItem() != Items.IRON_INGOT
                    || dokuro.getUses() != 2 || dokuro.getMaxUses() != 5
                    || dokuro.getXp() != 3 || dokuro.getDemand() != 1
                    || dokuro.getSpecialPriceDiff() != 7) {
                helper.fail("offer state was not preserved through the rebuild");
                return;
            }

            expectCoin(helper, CoinMap.convert(source, dimension("dmzsparking", "vegeta"))
                    .getBaseCostA(), "dragonminez_lightmans:pol_iron", 24);
            expectCoin(helper, CoinMap.convert(source, Level.OVERWORLD)
                    .getBaseCostA(), "lightmanscurrency:coin_iron", 24);
            expectCoin(helper, CoinMap.convert(source, dimension("dmzsparking", "imecka"))
                    .getBaseCostA(), "lightmanscurrency:coin_iron", 24);

            // Two emerald blocks = 14,400 units: no single stack holds it,
            // so the split spends both free cost slots - gold then iron.
            MerchantOffer blockSource = new MerchantOffer(
                    new ItemStack(Items.EMERALD_BLOCK, 2), ItemStack.EMPTY,
                    new ItemStack(Items.IRON_INGOT), 1, 5, 3, 0.05F, 0);
            MerchantOffer blockDokuro = CoinMap.convert(blockSource,
                    dimension("dragonminez", "namek"));
            expectCoin(helper, blockDokuro.getBaseCostA(),
                    "dragonminez_lightmans:dokuro_gold", 1);
            expectCoin(helper, blockDokuro.getCostB(),
                    "dragonminez_lightmans:dokuro_iron", 44);

            // issue #28: the yen table prices the goods, not the emeralds.
            // 8 sand at the override (25 each) = 200 -> two iron.
            MerchantOffer sandTrade = new MerchantOffer(
                    new ItemStack(Items.EMERALD, 1), ItemStack.EMPTY,
                    new ItemStack(Items.SAND, 8), 2, 5, 3, 0.05F, 0);
            expectCoin(helper, CoinMap.convert(sandTrade, Level.OVERWORLD)
                    .getBaseCostA(), "lightmanscurrency:coin_iron", 2);
            // Selling a diamond pays 25,000 x 500/800 = 15,625, rounded
            // to the nearest expressible figure: two gold.
            MerchantOffer diamondSell = new MerchantOffer(
                    new ItemStack(Items.DIAMOND, 1), ItemStack.EMPTY,
                    new ItemStack(Items.EMERALD, 1), 2, 5, 3, 0.05F, 0);
            expectCoin(helper, CoinMap.convert(diamondSell, Level.OVERWORLD)
                    .getResult(), "lightmanscurrency:coin_gold", 2);
            // A dynamic price (explorer map, destination rolled) keeps the
            // plain emerald rate: 1 emerald -> 8 iron.
            MerchantOffer mapTrade = new MerchantOffer(
                    new ItemStack(Items.EMERALD, 1), ItemStack.EMPTY,
                    new ItemStack(Items.FILLED_MAP, 1), 2, 5, 3, 0.05F, 0);
            expectCoin(helper, CoinMap.convert(mapTrade, Level.OVERWORLD)
                    .getBaseCostA(), "lightmanscurrency:coin_iron", 8);

            ServerConfig.DOKURO_ENABLED.set(false);
            MerchantOffer zenified = CoinMap.convert(blockSource,
                    dimension("dragonminez", "namek"));
            expectCoin(helper, zenified.getBaseCostA(),
                    "lightmanscurrency:coin_gold", 1);
            expectCoin(helper, zenified.getCostB(),
                    "lightmanscurrency:coin_iron", 44);
            expectCoin(helper, CoinMap.convert(source, dimension("dragonminez", "namek"))
                    .getBaseCostA(), "lightmanscurrency:coin_iron", 24);
            ServerConfig.POL_ENABLED.set(false);
            expectCoin(helper, CoinMap.convert(source, dimension("dmzsparking", "vegeta"))
                    .getBaseCostA(), "lightmanscurrency:coin_iron", 24);
            helper.succeed();
        } finally {
            ServerConfig.DOKURO_ENABLED.set(true);
            ServerConfig.POL_ENABLED.set(true);
        }
    }

    /** An offer without emeralds is returned untouched - same instance. */
    @GameTest(template = "empty")
    public static void emeraldless_offers_pass_through(GameTestHelper helper) {
        MerchantOffer plain = new MerchantOffer(new ItemStack(Items.IRON_INGOT, 2),
                new ItemStack(Items.APPLE), 3, 1, 0.05F);
        MerchantOffer same = CoinMap.convert(plain, Level.OVERWORLD);
        if (same != plain) {
            helper.fail("a non-emerald offer was rebuilt");
            return;
        }
        MerchantOffers list = new MerchantOffers();
        list.add(plain);
        CoinMap.convertAll(list, dimension("dragonminez", "namek"));
        if (list.get(0) != plain) {
            helper.fail("convertAll touched a non-emerald offer");
            return;
        }
        helper.succeed();
    }

    private static ResourceKey<Level> dimension(String namespace, String path) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(namespace, path));
    }

    @SuppressWarnings("unchecked")
    private static Entity spawn(GameTestHelper helper, EntityType<?> type, BlockPos pos) {
        return helper.spawn((EntityType<Entity>) type, pos);
    }

    private static boolean containsEmerald(MerchantOffer offer) {
        return isEmerald(offer.getBaseCostA()) || isEmerald(offer.getCostB())
                || isEmerald(offer.getResult());
    }

    private static boolean isEmerald(ItemStack stack) {
        return stack.getItem() == Items.EMERALD || stack.getItem() == Items.EMERALD_BLOCK;
    }

    private static void expectCoin(GameTestHelper helper, ItemStack stack,
            String expectedId, int expectedCount) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !expectedId.equals(id.toString())) {
            helper.fail("expected coin " + expectedId + " but found " + id);
            return;
        }
        if (stack.getCount() != expectedCount) {
            helper.fail("expected " + expectedCount + " of " + expectedId
                    + " but found " + stack.getCount());
        }
    }
}
