package org.bitwisemadness.dragonminezlightmans;

import io.github.lightman314.lightmanscurrency.common.blocks.CoinBlock;
import io.github.lightman314.lightmanscurrency.common.blocks.CoinpileBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The thirty-six storage forms behind this mod's three ladders (issues
 * #21 and #72): six tiers of coinpile and block of coins per chain, the
 * copper through netherite equivalents of Lightman's own storage blocks.
 *
 * <p>Both forms instantiate Lightman's own {@link CoinpileBlock} and
 * {@link CoinBlock} - neither is final - so the stock behaviour comes from
 * the classes that define it: the pile's facing and waterlogging, the
 * block's fall, and the loot pop on break that resolves through each
 * block's own registry key (this namespace, our shipped loot tables).
 * Properties mirror Lightman's registration: a map colour per material,
 * strength 3/6 and the metal sound.</p>
 */
public final class ModBlocks {

    /**
     * This mod's block registry, wired to the mod event bus by the entry
     * point before any registry event fires.
     */
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS,
                    DragonMineZLightmans.MOD_ID);

    public static final RegistryObject<Block> ZENI_COINPILE_COPPER =
            pile("zeni_coinpile_copper", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> ZENI_COINPILE_IRON =
            pile("zeni_coinpile_iron", MapColor.COLOR_LIGHT_GRAY);
    public static final RegistryObject<Block> ZENI_COINPILE_GOLD =
            pile("zeni_coinpile_gold", MapColor.GOLD);
    public static final RegistryObject<Block> ZENI_COINPILE_EMERALD =
            pile("zeni_coinpile_emerald", MapColor.EMERALD);
    public static final RegistryObject<Block> ZENI_COINPILE_DIAMOND =
            pile("zeni_coinpile_diamond", MapColor.DIAMOND);
    public static final RegistryObject<Block> ZENI_COINPILE_NETHERITE =
            pile("zeni_coinpile_netherite", MapColor.COLOR_BLACK);

    public static final RegistryObject<Block> ZENI_COINBLOCK_COPPER =
            coinBlock("zeni_coinblock_copper", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> ZENI_COINBLOCK_IRON =
            coinBlock("zeni_coinblock_iron", MapColor.COLOR_LIGHT_GRAY);
    public static final RegistryObject<Block> ZENI_COINBLOCK_GOLD =
            coinBlock("zeni_coinblock_gold", MapColor.GOLD);
    public static final RegistryObject<Block> ZENI_COINBLOCK_EMERALD =
            coinBlock("zeni_coinblock_emerald", MapColor.EMERALD);
    public static final RegistryObject<Block> ZENI_COINBLOCK_DIAMOND =
            coinBlock("zeni_coinblock_diamond", MapColor.DIAMOND);
    public static final RegistryObject<Block> ZENI_COINBLOCK_NETHERITE =
            coinBlock("zeni_coinblock_netherite", MapColor.COLOR_BLACK);

    public static final RegistryObject<Block> POL_COINPILE_COPPER =
            pile("pol_coinpile_copper", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> POL_COINPILE_IRON =
            pile("pol_coinpile_iron", MapColor.COLOR_LIGHT_GRAY);
    public static final RegistryObject<Block> POL_COINPILE_GOLD =
            pile("pol_coinpile_gold", MapColor.GOLD);
    public static final RegistryObject<Block> POL_COINPILE_EMERALD =
            pile("pol_coinpile_emerald", MapColor.EMERALD);
    public static final RegistryObject<Block> POL_COINPILE_DIAMOND =
            pile("pol_coinpile_diamond", MapColor.DIAMOND);
    public static final RegistryObject<Block> POL_COINPILE_NETHERITE =
            pile("pol_coinpile_netherite", MapColor.COLOR_BLACK);

    public static final RegistryObject<Block> POL_COINBLOCK_COPPER =
            coinBlock("pol_coinblock_copper", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> POL_COINBLOCK_IRON =
            coinBlock("pol_coinblock_iron", MapColor.COLOR_LIGHT_GRAY);
    public static final RegistryObject<Block> POL_COINBLOCK_GOLD =
            coinBlock("pol_coinblock_gold", MapColor.GOLD);
    public static final RegistryObject<Block> POL_COINBLOCK_EMERALD =
            coinBlock("pol_coinblock_emerald", MapColor.EMERALD);
    public static final RegistryObject<Block> POL_COINBLOCK_DIAMOND =
            coinBlock("pol_coinblock_diamond", MapColor.DIAMOND);
    public static final RegistryObject<Block> POL_COINBLOCK_NETHERITE =
            coinBlock("pol_coinblock_netherite", MapColor.COLOR_BLACK);

    public static final RegistryObject<Block> DOKURO_COINPILE_COPPER =
            pile("dokuro_coinpile_copper", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> DOKURO_COINPILE_IRON =
            pile("dokuro_coinpile_iron", MapColor.COLOR_LIGHT_GRAY);
    public static final RegistryObject<Block> DOKURO_COINPILE_GOLD =
            pile("dokuro_coinpile_gold", MapColor.GOLD);
    public static final RegistryObject<Block> DOKURO_COINPILE_EMERALD =
            pile("dokuro_coinpile_emerald", MapColor.EMERALD);
    public static final RegistryObject<Block> DOKURO_COINPILE_DIAMOND =
            pile("dokuro_coinpile_diamond", MapColor.DIAMOND);
    public static final RegistryObject<Block> DOKURO_COINPILE_NETHERITE =
            pile("dokuro_coinpile_netherite", MapColor.COLOR_BLACK);

    public static final RegistryObject<Block> DOKURO_COINBLOCK_COPPER =
            coinBlock("dokuro_coinblock_copper", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> DOKURO_COINBLOCK_IRON =
            coinBlock("dokuro_coinblock_iron", MapColor.COLOR_LIGHT_GRAY);
    public static final RegistryObject<Block> DOKURO_COINBLOCK_GOLD =
            coinBlock("dokuro_coinblock_gold", MapColor.GOLD);
    public static final RegistryObject<Block> DOKURO_COINBLOCK_EMERALD =
            coinBlock("dokuro_coinblock_emerald", MapColor.EMERALD);
    public static final RegistryObject<Block> DOKURO_COINBLOCK_DIAMOND =
            coinBlock("dokuro_coinblock_diamond", MapColor.DIAMOND);
    public static final RegistryObject<Block> DOKURO_COINBLOCK_NETHERITE =
            coinBlock("dokuro_coinblock_netherite", MapColor.COLOR_BLACK);

    private ModBlocks() {
    }

    private static RegistryObject<Block> pile(String id, MapColor color) {
        return BLOCKS.register(id,
                () -> new CoinpileBlock(properties(color)));
    }

    private static RegistryObject<Block> coinBlock(String id, MapColor color) {
        return BLOCKS.register(id, () -> new CoinBlock(properties(color)));
    }

    private static BlockBehaviour.Properties properties(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(3.0F, 6.0F)
                .sound(SoundType.METAL);
    }
}
