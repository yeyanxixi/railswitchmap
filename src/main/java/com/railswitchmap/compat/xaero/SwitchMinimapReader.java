package com.railswitchmap.compat.xaero;

import com.railswitchmap.RailSwitchConfig;
import com.railswitchmap.switchdata.SwitchMarker;
import net.minecraft.client.Minecraft;
import xaero.hud.minimap.element.render.MinimapElementReader;

/**
 * Geometry and metadata of switch markers on the minimap. The minimap has no hover / click
 * handling, so only the map related metadata matters here.
 */
public final class SwitchMinimapReader extends MinimapElementReader<SwitchMarker, SwitchMinimapRenderContext> {
    @Override
    public boolean isHidden(SwitchMarker element, SwitchMinimapRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        return !element.loaded || mc.level == null || !mc.level.dimension().equals(element.dimension);
    }

    @Override
    public double getRenderX(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return element.pos.getX() + 0.5;
    }

    @Override
    public double getRenderY(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return element.pos.getY() + 0.5;
    }

    @Override
    public double getRenderZ(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return element.pos.getZ() + 0.5;
    }

    private static int halfBox() {
        double size = XaeroIcons.CELL * XaeroIcons.MINIMAP_SCALE * RailSwitchConfig.CLIENT.iconScale.get();
        return (int) Math.ceil(size * 0.575) + 4;
    }

    @Override
    public int getInteractionBoxLeft(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return -halfBox();
    }

    @Override
    public int getInteractionBoxRight(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return halfBox();
    }

    @Override
    public int getInteractionBoxTop(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return -halfBox();
    }

    @Override
    public int getInteractionBoxBottom(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return halfBox();
    }

    @Override
    public int getRenderBoxLeft(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return -halfBox() - 4;
    }

    @Override
    public int getRenderBoxRight(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return halfBox() + 4;
    }

    @Override
    public int getRenderBoxTop(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return -halfBox() - 4;
    }

    @Override
    public int getRenderBoxBottom(SwitchMarker element, SwitchMinimapRenderContext context, float partialTicks) {
        return halfBox() + 4;
    }

    @Override
    public int getLeftSideLength(SwitchMarker element, Minecraft mc) {
        return 9;
    }

    @Override
    public String getMenuName(SwitchMarker element) {
        return XaeroIcons.displayName(element);
    }

    @Override
    public String getFilterName(SwitchMarker element) {
        return XaeroIcons.displayName(element);
    }

    @Override
    public int getMenuTextFillLeftPadding(SwitchMarker element) {
        return 0;
    }

    @Override
    public int getRightClickTitleBackgroundColor(SwitchMarker element) {
        return XaeroIcons.titleColor(element);
    }

    @Override
    public boolean shouldScaleBoxWithOptionalScale() {
        return false;
    }
}
