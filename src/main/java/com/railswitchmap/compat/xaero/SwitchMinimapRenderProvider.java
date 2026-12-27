package com.railswitchmap.compat.xaero;

import com.railswitchmap.client.SwitchStore;
import com.railswitchmap.switchdata.SwitchMarker;
import java.util.Iterator;
import net.minecraft.client.Minecraft;
import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderProvider;

/**
 * Feeds the switches in chunks loaded around the player to the minimap renderer.
 */
public final class SwitchMinimapRenderProvider extends MinimapElementRenderProvider<SwitchMarker, SwitchMinimapRenderContext> {
    private Iterator<SwitchMarker> iterator;

    @Override
    public void begin(MinimapElementRenderLocation location, SwitchMinimapRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        this.iterator = null;
        if (mc.level == null) {
            return;
        }
        this.iterator = SwitchStore.get().markersIn(mc.level.dimension(), false).iterator();
    }

    @Override
    public boolean hasNext(MinimapElementRenderLocation location, SwitchMinimapRenderContext context) {
        return this.iterator != null && this.iterator.hasNext();
    }

    @Override
    public SwitchMarker getNext(MinimapElementRenderLocation location, SwitchMinimapRenderContext context) {
        return this.iterator.next();
    }

    @Override
    public void end(MinimapElementRenderLocation location, SwitchMinimapRenderContext context) {
        this.iterator = null;
    }
}
