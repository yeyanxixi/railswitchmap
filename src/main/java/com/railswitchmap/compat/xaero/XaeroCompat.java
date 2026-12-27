package com.railswitchmap.compat.xaero;

import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;

/**
 * Entry point for all Xaero-specific code. Xaero classes are only touched from the dedicated
 * integration classes, and only when the corresponding mod is actually installed.
 */
public final class XaeroCompat {
    private static final boolean HAS_WORLDMAP = ModList.get().isLoaded("xaeroworldmap");
    private static final boolean HAS_MINIMAP = ModList.get().isLoaded("xaerominimap");

    private XaeroCompat() {
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        if (HAS_WORLDMAP) {
            WorldMapIntegration.tick(mc);
        }
        if (HAS_MINIMAP) {
            MinimapIntegration.tick(mc);
        }
    }
}
