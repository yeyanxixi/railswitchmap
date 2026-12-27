package com.railswitchmap.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Only applies our GuiMap mixin when Xaero's World Map is actually installed.
 */
public final class RailSwitchMapMixinPlugin implements IMixinConfigPlugin {
    private static final String WORLDMAP_GUIMAP = "xaero/map/gui/GuiMap.class";
    private boolean worldMapPresent;

    @Override
    public void onLoad(String mixinPackage) {
        this.worldMapPresent = RailSwitchMapMixinPlugin.class.getClassLoader().getResource(WORLDMAP_GUIMAP) != null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return this.worldMapPresent;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
