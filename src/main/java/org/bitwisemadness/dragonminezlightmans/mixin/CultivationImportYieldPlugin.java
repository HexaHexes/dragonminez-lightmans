package org.bitwisemadness.dragonminezlightmans.mixin;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The import-payment ownership gate on
 * {@code dragonminez_lightmans.mixins.json} (owner ruling 2026-12-19,
 * A114 canon): while dragonminez_cultivation ships, CULTIVATION owns
 * the technique-import payment surface (its A77 meridian pricing), so
 * this plugin withholds {@link CultivationImportYield#YIELDED} -
 * {@code ImportTechniquePaymentMixin} - and everything else applies as
 * before. Cultivation-only-absent packs see no change at all.
 *
 * <p>The decision is logged once at config load, so a boot documents
 * its own precedence. Same class-presence shape as cultivation's own
 * {@code LightmansPaymentYieldPlugin} (the {@code SBPMixinPlugin}
 * pattern from dmz-cult-backpack): mixin configs prepare before
 * {@code ModList} is guaranteed, so the probe reads the classpath, not
 * the mod list.</p>
 */
public final class CultivationImportYieldPlugin
        implements IMixinConfigPlugin {

    /** States the gate decision once, so runs can be grepped for it. */
    private static final String DECISION =
            "Import payment mixins {} (dragonminez_cultivation {})";

    private static final Logger LOGGER = LogUtils.getLogger();

    private boolean cultivationPresent;

    @Override
    public void onLoad(String configPackage) {
        cultivationPresent = CultivationImportYield.classPresent(
                CultivationImportYieldPlugin.class.getClassLoader(),
                CultivationImportYield.CULTIVATION_MAIN);
        LOGGER.info(DECISION,
                cultivationPresent ? "yielded" : "applied",
                cultivationPresent ? "present" : "absent");
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName,
                                    String mixinClassName) {
        return CultivationImportYield.applies(cultivationPresent,
                mixinClassName);
    }

    @Override
    public void acceptTargets(Set<String> myTargets,
                              Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass,
                         String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass,
                          String mixinClassName, IMixinInfo mixinInfo) {
    }
}
