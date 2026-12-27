package com.railswitchmap.compat.xaero;

import com.railswitchmap.RailSwitchMap;
import com.railswitchmap.switchdata.SwitchDirection;
import com.railswitchmap.switchdata.SwitchMarker;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Shared constants for drawing switch markers on Xaero's maps.
 *
 * <p>The atlas is a 512x512 texture of 32x32 cells (see {@code tools/generate_icons.py}).
 * Columns 0-8 hold the switch glyphs, mirroring the in-game track switch overlay: the four
 * switch shapes (3-way, left/right, left/straight, right/straight) with the active route drawn
 * bright and the unused branches dimmed. Rows 0-1 are andesite (manual) and brass (automatic)
 * badges, rows 2-3 are the same badges greyed out for redstone-locked switches, and cell
 * (column 9, row 0) is the padlock drawn in the bottom-right corner of locked switches.</p>
 */
public final class XaeroIcons {
    public static final ResourceLocation ATLAS =
            ResourceLocation.fromNamespaceAndPath(RailSwitchMap.MODID, "textures/gui/switch_icons.png");
    public static final int CELL = 32;
    public static final int SHEET = 512;
    public static final int LOCK_COLUMN = 9;
    public static final int LOCK_U = LOCK_COLUMN * CELL;
    public static final int LOCK_V = 0;

    /** Icon size on the world map at {@code iconScale = 1.0}: 32 px cell * 1.5 = 48 GUI pixels. */
    public static final float WORLD_SCALE = 1.5F;
    /** Icon size on the minimap at {@code iconScale = 1.0}: 32 px cell * 0.75 = 24 GUI pixels. */
    public static final float MINIMAP_SCALE = 0.75F;

    private XaeroIcons() {
    }

    /** Which atlas column (0-8) matches the switch shape and its selected route. */
    public static int glyphColumn(SwitchMarker marker) {
        boolean straight = marker.exitStraight;
        boolean left = marker.exitLeft;
        boolean right = marker.exitRight;
        SwitchDirection direction = marker.direction;

        if (straight && left && right) {
            return switch (direction) {
                case LEFT -> 1;
                case RIGHT -> 2;
                default -> 0;
            };
        }
        if (straight && left) {
            return direction == SwitchDirection.LEFT ? 4 : 3;
        }
        if (straight && right) {
            return direction == SwitchDirection.RIGHT ? 6 : 5;
        }
        if (left && right) {
            return direction == SwitchDirection.RIGHT ? 8 : 7;
        }
        // Degenerate / single-exit switches: draw the matching branch of the 3-way glyph.
        if (left && !straight && !right) {
            return 1;
        }
        if (right && !straight && !left) {
            return 2;
        }
        return 0;
    }

    public static int iconU(SwitchMarker marker) {
        return glyphColumn(marker) * CELL;
    }

    public static int iconV(SwitchMarker marker) {
        int row = (marker.brass ? 1 : 0) + (marker.locked ? 2 : 0);
        return row * CELL;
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
