package com.railswitchmap.compat.xaero;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRenderer;

/**
 * Per-frame state shared between our world map element renderer, provider and reader.
 */
public final class SwitchWorldRenderContext {
    public ResourceKey<Level> mapDimId;
    public double mapDimDiv = 1.0;
    public MultiTextureRenderTypeRenderer iconRenderer;
}
