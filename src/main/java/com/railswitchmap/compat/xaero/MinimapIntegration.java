package com.railswitchmap.compat.xaero;

import net.minecraft.client.Minecraft;
import xaero.common.HudMod;
import xaero.hud.minimap.Minimap;
import xaero.hud.minimap.element.render.over.MinimapElementOverMapRendererHandler;

/**
 * Registers our minimap element renderer once Xaero's Minimap handler exists.
 */
public final class MinimapIntegration {
    private static SwitchMinimapRenderer renderer;
    private static MinimapElementOverMapRendererHandler installedOn;

    private MinimapIntegration() {
    }

    public static void tick(Minecraft mc) {
        HudMod hud = HudMod.INSTANCE;
        if (hud == null) {
            return;
        }
        Minimap minimap = hud.getMinimap();
        if (minimap == null) {
            return;
        }
        MinimapElementOverMapRendererHandler handler = minimap.getOverMapRendererHandler();
        if (handler == null || handler == installedOn) {
            return;
        }
        if (renderer == null) {
            renderer = new SwitchMinimapRenderer();
        }
        handler.add(renderer);
        installedOn = handler;
    }
}
