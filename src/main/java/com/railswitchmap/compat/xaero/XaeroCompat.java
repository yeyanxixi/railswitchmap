package com.railswitchmap.compat.xaero;

import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;

/**
 * Entry point for all Xaero-specific code. Xaero classes are only touched from the dedicated
 * integration classes, and only when Xaero's World Map is actually installed.
 */
public final class XaeroCompat {
    private static final boolean HAS_WORLDMAP = ModList.get().isLoaded("xaeroworldmap");

    private XaeroCompat() {
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        if (HAS_WORLDMAP) {
            WorldMapIntegration.tick(mc);
        }
    }
}
