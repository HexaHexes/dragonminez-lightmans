package org.bitwisemadness.dragonminezlightmans;

import io.github.lightman314.lightmanscurrency.common.items.CoinItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;

/**
 * The twelve coin items behind the Pol and Dokuro chains (issue #5): six
 * tiers per currency, mirroring Lightman's Currency's own coin ladder.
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

    private static RegistryObject<Item> registerCoin(String name) {
        return ITEMS.register(name, () -> new CoinItem(new Item.Properties()));
    }
}
