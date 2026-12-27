package com.railswitchmap.compat.xaero;

import com.railswitchmap.RailSwitchConfig;
import com.railswitchmap.client.SwitchStore;
import com.railswitchmap.switchdata.SwitchMarker;
import java.util.Iterator;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.map.element.MapElementRenderProvider;
import xaero.map.element.render.ElementRenderLocation;

/**
 * Feeds the switch markers of the dimension currently shown on the world map to the renderer.
 */
public final class SwitchWorldRenderProvider extends MapElementRenderProvider<SwitchMarker, SwitchWorldRenderContext> {
    private Iterator<SwitchMarker> iterator;

    @Override
    public void begin(ElementRenderLocation location, SwitchWorldRenderContext context) {
        this.begin(location.getIndex(), context);
    }

    @Override
    public boolean hasNext(ElementRenderLocation location, SwitchWorldRenderContext context) {
        return this.hasNext(location.getIndex(), context);
    }

    @Override
    public SwitchMarker getNext(ElementRenderLocation location, SwitchWorldRenderContext context) {
        return this.getNext(location.getIndex(), context);
    }

    @Override
    public void end(ElementRenderLocation location, SwitchWorldRenderContext context) {
        this.end(location.getIndex(), context);
    }

    @Override
    public void begin(int location, SwitchWorldRenderContext context) {
        ResourceKey<Level> dimension = context.mapDimId;
        this.iterator = null;
        if (dimension == null) {
            return;
        }
        List<SwitchMarker> markers = SwitchStore.get().markersIn(dimension, RailSwitchConfig.CLIENT.showRemembered.get());
        this.iterator = markers.iterator();
    }

    @Override
    public boolean hasNext(int location, SwitchWorldRenderContext context) {
        return this.iterator != null && this.iterator.hasNext();
    }

    @Override
    public SwitchMarker getNext(int location, SwitchWorldRenderContext context) {
        return this.iterator.next();
    }

    @Override
    public void end(int location, SwitchWorldRenderContext context) {
        this.iterator = null;
    }
}
