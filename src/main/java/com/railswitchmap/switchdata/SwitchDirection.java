package com.railswitchmap.switchdata;

import com.railwayteam.railways.content.switches.TrackSwitchBlock.SwitchState;
import net.minecraft.network.chat.Component;

/**
 * The selected route of a track switch, decoupled from Steam 'n' Rails' internal enum so that
 * the client cache can be serialised and rendered without touching block entities.
 */
public enum SwitchDirection {
    STRAIGHT("straight", 0),
    LEFT("left", 1),
    RIGHT("right", 2);

    private static final SwitchDirection[] VALUES = values();

    private final String key;
    private final int iconColumn;

    SwitchDirection(String key, int iconColumn) {
        this.key = key;
        this.iconColumn = iconColumn;
    }

    /** Lang key suffix, also used in the icon atlas column order. */
    public String key() {
        return this.key;
    }

    /** Column in {@code textures/gui/switch_icons.png}: 0 = straight, 1 = left, 2 = right. */
    public int iconColumn() {
        return this.iconColumn;
    }

    public Component displayName() {
        return Component.translatable("railswitchmap.direction." + this.key);
    }

    /** Maps a Steam 'n' Rails switch state to our direction enum. */
    public static SwitchDirection fromState(SwitchState state) {
        if (state == null) {
            return STRAIGHT;
        }
        return switch (state) {
            case NORMAL -> STRAIGHT;
            case REVERSE_LEFT -> LEFT;
            case REVERSE_RIGHT -> RIGHT;
        };
    }

    /** Lenient inverse of {@link #key()} for cache loading. */
    public static SwitchDirection fromKey(String key) {
        for (SwitchDirection direction : VALUES) {
            if (direction.key.equals(key)) {
                return direction;
            }
        }
        return STRAIGHT;
    }
}
