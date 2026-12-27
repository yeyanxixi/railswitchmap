package com.railswitchmap.compat.xaero;

import com.railswitchmap.RailSwitchMap;
import com.railswitchmap.switchdata.SwitchMarker;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Shared constants for drawing switch markers on Xaero's maps.
 *
 * <p>The atlas is a 64x64 texture made of 16x16 cells: columns 0-2 are the straight / left / right
 * route of the switch, rows 0-1 are andesite (manual) and brass (automatic) switches, and cell
 * (column 3, row 0) is the little padlock shown on locked switches.</p>
 */
public final class XaeroIcons {
    public static final ResourceLocation ATLAS =
            ResourceLocation.fromNamespaceAndPath(RailSwitchMap.MODID, "textures/gui/switch_icons.png");
    public static final int CELL = 16;
    public static final int SHEET = 64;
    public static final int LOCK_U = 48;
    public static final int LOCK_V = 0;

    private XaeroIcons() {
    }

    public static int iconU(SwitchMarker marker) {
        return marker.direction.iconColumn() * CELL;
    }

    public static int iconV(SwitchMarker marker) {
        return (marker.brass ? 1 : 0) * CELL;
    }

    public static String displayName(SwitchMarker marker) {
        String key = marker.brass ? "block.railways.track_switch_brass" : "block.railways.track_switch_andesite";
        return Component.translatable(key).getString();
    }

    /** Title background colour of the right click menu (opaque ARGB). */
    public static int titleColor(SwitchMarker marker) {
        return marker.brass ? 0xFFB8862B : 0xFF6B7075;
    }
}
