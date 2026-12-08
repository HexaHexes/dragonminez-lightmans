package org.bitwisemadness.dragonminezlightmans;

import io.github.lightman314.lightmanscurrency.common.items.CoinItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;

/**
 * The eighteen coin items behind this mod's three chains (issues #5 and
 * #39): six tiers per currency, mirroring Lightman's Currency's own coin
 * ladder.
 *
 * <p>They register as Lightman's {@link CoinItem} with stock properties (a
 * full stack of 64, exactly like LC's own coins), so every
 * {@code instanceof CoinItem} check inside LC treats them as first-class
 * coins. Chain membership itself comes from {@link CurrencyChains}, not from
 * the item class.</p>
 */
public final class ModItems {

    /**
     * This mod's item registry, wired to the mod event bus by the entry
     * point before any registry event fires.
     */
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DragonMineZLightmans.MOD_ID);

    public static final RegistryObject<Item> ZENI_COPPER = registerCoin("zeni_copper");
    public static final RegistryObject<Item> ZENI_IRON = registerCoin("zeni_iron");
    public static final RegistryObject<Item> ZENI_GOLD = registerCoin("zeni_gold");
    public static final RegistryObject<Item> ZENI_EMERALD = registerCoin("zeni_emerald");
    public static final RegistryObject<Item> ZENI_DIAMOND = registerCoin("zeni_diamond");
    public static final RegistryObject<Item> ZENI_NETHERITE = registerCoin("zeni_netherite");

    public static final RegistryObject<Item> POL_COPPER = registerCoin("pol_copper");
    public static final RegistryObject<Item> POL_IRON = registerCoin("pol_iron");
    public static final RegistryObject<Item> POL_GOLD = registerCoin("pol_gold");
    public static final RegistryObject<Item> POL_EMERALD = registerCoin("pol_emerald");
    public static final RegistryObject<Item> POL_DIAMOND = registerCoin("pol_diamond");
    public static final RegistryObject<Item> POL_NETHERITE = registerCoin("pol_netherite");

    public static final RegistryObject<Item> DOKURO_COPPER = registerCoin("dokuro_copper");
    public static final RegistryObject<Item> DOKURO_IRON = registerCoin("dokuro_iron");
    public static final RegistryObject<Item> DOKURO_GOLD = registerCoin("dokuro_gold");
    public static final RegistryObject<Item> DOKURO_EMERALD = registerCoin("dokuro_emerald");
    public static final RegistryObject<Item> DOKURO_DIAMOND = registerCoin("dokuro_diamond");
    public static final RegistryObject<Item> DOKURO_NETHERITE = registerCoin("dokuro_netherite");

    // --- storage forms (issues #21 and #72): a block item per block -----

    public static final RegistryObject<Item> ZENI_COINPILE_COPPER =
            blockItem(ModBlocks.ZENI_COINPILE_COPPER);
    public static final RegistryObject<Item> ZENI_COINPILE_IRON =
            blockItem(ModBlocks.ZENI_COINPILE_IRON);
    public static final RegistryObject<Item> ZENI_COINPILE_GOLD =
            blockItem(ModBlocks.ZENI_COINPILE_GOLD);
    public static final RegistryObject<Item> ZENI_COINPILE_EMERALD =
            blockItem(ModBlocks.ZENI_COINPILE_EMERALD);
    public static final RegistryObject<Item> ZENI_COINPILE_DIAMOND =
            blockItem(ModBlocks.ZENI_COINPILE_DIAMOND);
    public static final RegistryObject<Item> ZENI_COINPILE_NETHERITE =
            blockItem(ModBlocks.ZENI_COINPILE_NETHERITE);
    public static final RegistryObject<Item> ZENI_COINBLOCK_COPPER =
            blockItem(ModBlocks.ZENI_COINBLOCK_COPPER);
    public static final RegistryObject<Item> ZENI_COINBLOCK_IRON =
            blockItem(ModBlocks.ZENI_COINBLOCK_IRON);
    public static final RegistryObject<Item> ZENI_COINBLOCK_GOLD =
            blockItem(ModBlocks.ZENI_COINBLOCK_GOLD);
    public static final RegistryObject<Item> ZENI_COINBLOCK_EMERALD =
            blockItem(ModBlocks.ZENI_COINBLOCK_EMERALD);
    public static final RegistryObject<Item> ZENI_COINBLOCK_DIAMOND =
            blockItem(ModBlocks.ZENI_COINBLOCK_DIAMOND);
    public static final RegistryObject<Item> ZENI_COINBLOCK_NETHERITE =
            blockItem(ModBlocks.ZENI_COINBLOCK_NETHERITE);

    public static final RegistryObject<Item> POL_COINPILE_COPPER =
            blockItem(ModBlocks.POL_COINPILE_COPPER);
    public static final RegistryObject<Item> POL_COINPILE_IRON =
            blockItem(ModBlocks.POL_COINPILE_IRON);
    public static final RegistryObject<Item> POL_COINPILE_GOLD =
            blockItem(ModBlocks.POL_COINPILE_GOLD);
    public static final RegistryObject<Item> POL_COINPILE_EMERALD =
            blockItem(ModBlocks.POL_COINPILE_EMERALD);
    public static final RegistryObject<Item> POL_COINPILE_DIAMOND =
            blockItem(ModBlocks.POL_COINPILE_DIAMOND);
    public static final RegistryObject<Item> POL_COINPILE_NETHERITE =
            blockItem(ModBlocks.POL_COINPILE_NETHERITE);
    public static final RegistryObject<Item> POL_COINBLOCK_COPPER =
            blockItem(ModBlocks.POL_COINBLOCK_COPPER);
    public static final RegistryObject<Item> POL_COINBLOCK_IRON =
            blockItem(ModBlocks.POL_COINBLOCK_IRON);
    public static final RegistryObject<Item> POL_COINBLOCK_GOLD =
            blockItem(ModBlocks.POL_COINBLOCK_GOLD);
    public static final RegistryObject<Item> POL_COINBLOCK_EMERALD =
            blockItem(ModBlocks.POL_COINBLOCK_EMERALD);
    public static final RegistryObject<Item> POL_COINBLOCK_DIAMOND =
            blockItem(ModBlocks.POL_COINBLOCK_DIAMOND);
    public static final RegistryObject<Item> POL_COINBLOCK_NETHERITE =
            blockItem(ModBlocks.POL_COINBLOCK_NETHERITE);
    public static final RegistryObject<Item> DOKURO_COINPILE_COPPER =
            blockItem(ModBlocks.DOKURO_COINPILE_COPPER);
    public static final RegistryObject<Item> DOKURO_COINPILE_IRON =
            blockItem(ModBlocks.DOKURO_COINPILE_IRON);
    public static final RegistryObject<Item> DOKURO_COINPILE_GOLD =
            blockItem(ModBlocks.DOKURO_COINPILE_GOLD);
    public static final RegistryObject<Item> DOKURO_COINPILE_EMERALD =
            blockItem(ModBlocks.DOKURO_COINPILE_EMERALD);
    public static final RegistryObject<Item> DOKURO_COINPILE_DIAMOND =
            blockItem(ModBlocks.DOKURO_COINPILE_DIAMOND);
    public static final RegistryObject<Item> DOKURO_COINPILE_NETHERITE =
            blockItem(ModBlocks.DOKURO_COINPILE_NETHERITE);
    public static final RegistryObject<Item> DOKURO_COINBLOCK_COPPER =
            blockItem(ModBlocks.DOKURO_COINBLOCK_COPPER);
    public static final RegistryObject<Item> DOKURO_COINBLOCK_IRON =
            blockItem(ModBlocks.DOKURO_COINBLOCK_IRON);
    public static final RegistryObject<Item> DOKURO_COINBLOCK_GOLD =
            blockItem(ModBlocks.DOKURO_COINBLOCK_GOLD);
    public static final RegistryObject<Item> DOKURO_COINBLOCK_EMERALD =
            blockItem(ModBlocks.DOKURO_COINBLOCK_EMERALD);
    public static final RegistryObject<Item> DOKURO_COINBLOCK_DIAMOND =
            blockItem(ModBlocks.DOKURO_COINBLOCK_DIAMOND);
    public static final RegistryObject<Item> DOKURO_COINBLOCK_NETHERITE =
            blockItem(ModBlocks.DOKURO_COINBLOCK_NETHERITE);

    private ModItems() {
    }

    /**
     * A chain's coins in ladder order (copper first), as suppliers so the
     * chain builder can run as soon as the registry holds the items.
     *
     * @param chain one of {@link CurrencyChainSpec#CHAINS}
     * @return the six tier suppliers of that chain's ladder
     * @throws IllegalArgumentException if the chain is not one of ours
     */
    public static List<Supplier<Item>> coinsFor(String chain) {
        if (CurrencyChainSpec.ZENI_CHAIN.equals(chain)) {
            return List.of(ZENI_COPPER, ZENI_IRON, ZENI_GOLD,
                    ZENI_EMERALD, ZENI_DIAMOND, ZENI_NETHERITE);
        }
        if (CurrencyChainSpec.POL_CHAIN.equals(chain)) {
            return List.of(POL_COPPER, POL_IRON, POL_GOLD, POL_EMERALD,
                    POL_DIAMOND, POL_NETHERITE);
        }
        if (CurrencyChainSpec.DOKURO_CHAIN.equals(chain)) {
            return List.of(DOKURO_COPPER, DOKURO_IRON, DOKURO_GOLD,
                    DOKURO_EMERALD, DOKURO_DIAMOND, DOKURO_NETHERITE);
        }
        throw new IllegalArgumentException("not a chain of this mod: " + chain);
    }

    /**
     * Every storage-form item, in ladder order per chain, as suppliers so
     * the creative tab can accept them alongside the coins.
     *
     * @return the thirty-six block item suppliers of all three chains
     */
    public static List<Supplier<Item>> storageItems() {
        return List.of(
                ZENI_COINPILE_COPPER, ZENI_COINPILE_IRON, ZENI_COINPILE_GOLD,
                ZENI_COINPILE_EMERALD, ZENI_COINPILE_DIAMOND,
                ZENI_COINPILE_NETHERITE,
                ZENI_COINBLOCK_COPPER, ZENI_COINBLOCK_IRON, ZENI_COINBLOCK_GOLD,
                ZENI_COINBLOCK_EMERALD, ZENI_COINBLOCK_DIAMOND,
                ZENI_COINBLOCK_NETHERITE,
                POL_COINPILE_COPPER, POL_COINPILE_IRON, POL_COINPILE_GOLD,
                POL_COINPILE_EMERALD, POL_COINPILE_DIAMOND,
                POL_COINPILE_NETHERITE,
                POL_COINBLOCK_COPPER, POL_COINBLOCK_IRON, POL_COINBLOCK_GOLD,
                POL_COINBLOCK_EMERALD, POL_COINBLOCK_DIAMOND,
                POL_COINBLOCK_NETHERITE,
                DOKURO_COINPILE_COPPER, DOKURO_COINPILE_IRON,
                DOKURO_COINPILE_GOLD, DOKURO_COINPILE_EMERALD,
                DOKURO_COINPILE_DIAMOND, DOKURO_COINPILE_NETHERITE,
                DOKURO_COINBLOCK_COPPER, DOKURO_COINBLOCK_IRON,
                DOKURO_COINBLOCK_GOLD, DOKURO_COINBLOCK_EMERALD,
                DOKURO_COINBLOCK_DIAMOND, DOKURO_COINBLOCK_NETHERITE);
    }

    private static RegistryObject<Item> registerCoin(String name) {
        return ITEMS.register(name, () -> new CoinItem(new Item.Properties()));
    }

    /**
     * The block item for one registered storage block, named after the
     * block so the two registries stay in lockstep (issue #21).
     *
     * @param block the registered block
     * @return the item registry object for it
     */
    private static RegistryObject<Item> blockItem(RegistryObject<Block> block) {
        return ITEMS.register(block.getId().getPath(),
                () -> new BlockItem(block.get(), new Item.Properties()));
    }
}
