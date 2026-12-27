package com.railswitchmap.compat.xaero;

import net.minecraft.client.Minecraft;
import xaero.map.WorldMap;
import xaero.map.element.MapElementRenderHandler;

/**
 * Registers our element renderer into Xaero's World Map once its element handler exists.
 */
public final class WorldMapIntegration {
    private static SwitchWorldRenderer renderer;
    private static MapElementRenderHandler installedOn;

    private WorldMapIntegration() {
    }

    public static void tick(Minecraft mc) {
        MapElementRenderHandler handler = WorldMap.mapElementRenderHandler;
        if (handler == null || handler == installedOn) {
            return;
        }
        if (renderer == null) {
            renderer = new SwitchWorldRenderer();
        }
        handler.add(renderer);
        installedOn = handler;
    }
}
