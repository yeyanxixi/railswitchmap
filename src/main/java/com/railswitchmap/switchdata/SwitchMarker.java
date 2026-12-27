package com.railswitchmap.switchdata;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * A track switch known to the client. Instances are kept in {@code SwitchStore} and are reused
 * across frames, which is what Xaero's map element system relies on for hover / click tracking.
 */
public final class SwitchMarker {
    /** Dimension the switch lives in. */
    public final ResourceKey<Level> dimension;
    /** Immutable position of the switch block. */
    public final BlockPos pos;

    /** Horizontal facing of the switch block. */
    public volatile Direction facing = Direction.NORTH;
    /** True for the automatic brass switch, false for the manual andesite switch. */
    public volatile boolean brass;
    /** Currently selected route. */
    public volatile SwitchDirection direction = SwitchDirection.STRAIGHT;
    /** True while the switch is locked by a redstone signal. */
    public volatile boolean locked;
    /** True while the switch is inside a chunk loaded on the client (state is live). */
    public volatile boolean loaded;
    /** Last time (epoch millis) the switch was seen or changed. */
    public volatile long lastSeen;

    /**
     * Client-side optimistic state (millis). While {@code now < optimisticUntil} the scanner will
     * not overwrite {@link #direction} with a not-yet-updated block entity value.
     */
    public volatile long optimisticUntil;

    public SwitchMarker(ResourceKey<Level> dimension, BlockPos pos) {
        this.dimension = dimension;
        this.pos = pos;
    }

    public String dimensionId() {
        return this.dimension.location().toString();
    }
}
