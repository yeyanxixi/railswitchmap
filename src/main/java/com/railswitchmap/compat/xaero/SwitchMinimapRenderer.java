package com.railswitchmap.compat.xaero;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.railswitchmap.RailSwitchConfig;
import com.railswitchmap.switchdata.SwitchMarker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.joml.Matrix4f;
import xaero.common.HudMod;
import xaero.common.graphics.CustomRenderTypes;
import xaero.common.graphics.renderer.multitexture.MultiTextureRenderTypeRenderer;
import xaero.common.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;
import xaero.hud.minimap.element.render.MinimapElementRenderInfo;
import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderer;
import xaero.hud.render.util.RenderBufferUtil;

/**
 * Draws switch icons on the Xaero's Minimap HUD ("over map" element layer).
 */
public final class SwitchMinimapRenderer extends MinimapElementRenderer<SwitchMarker, SwitchMinimapRenderContext> {
    private final SwitchMinimapRenderContext renderContext;

    public SwitchMinimapRenderer() {
        this(new SwitchMinimapRenderContext(), new SwitchMinimapRenderProvider(), new SwitchMinimapReader());
    }

    private SwitchMinimapRenderer(SwitchMinimapRenderContext context, SwitchMinimapRenderProvider provider, SwitchMinimapReader reader) {
        super(reader, provider, context);
        this.renderContext = context;
    }

    @Override
    public int getOrder() {
        return 150;
    }

    @Override
    public boolean shouldRender(MinimapElementRenderLocation location) {
        return location == MinimapElementRenderLocation.OVER_MINIMAP && RailSwitchConfig.CLIENT.showOnMinimap.get();
    }

    @Override
    public void preRender(MinimapElementRenderInfo renderInfo, BufferSource vanillaBufferSource,
                          MultiTextureRenderTypeRendererProvider rendererProvider) {
        RenderSystem.disableDepthTest();
        vanillaBufferSource.endBatch();
        this.renderContext.iconRenderer = rendererProvider.getRenderer(
                texture -> RenderSystem.setShaderTexture(0, texture),
                MultiTextureRenderTypeRendererProvider::defaultTextureBind,
                CustomRenderTypes.GUI_NEAREST);
    }

    @Override
    public void postRender(MinimapElementRenderInfo renderInfo, BufferSource vanillaBufferSource,
                           MultiTextureRenderTypeRendererProvider rendererProvider) {
        MultiTextureRenderTypeRenderer renderer = this.renderContext.iconRenderer;
        this.renderContext.iconRenderer = null;
        if (renderer != null) {
            rendererProvider.draw(renderer);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
    }

    @Override
    public boolean renderElement(SwitchMarker element, boolean highlighted, boolean outOfBounds, double optionalDepth,
                                 float optionalScale, double partialX, double partialY, MinimapElementRenderInfo renderInfo,
                                 GuiGraphics guiGraphics, BufferSource vanillaBufferSource) {
        MultiTextureRenderTypeRenderer renderer = this.renderContext.iconRenderer;
        if (renderer == null || outOfBounds) {
            return false;
        }
        int textureId = Minecraft.getInstance().getTextureManager().getTexture(XaeroIcons.ATLAS).getId();

        // optionalScale maps the minimap's pre-scaled pose back to GUI pixels.
        float scale = optionalScale * RailSwitchConfig.CLIENT.iconScale.get().floatValue() * XaeroIcons.MINIMAP_SCALE;
        if (highlighted) {
            scale *= 1.15F;
        }
        int size = Math.max(6, Math.round(XaeroIcons.CELL * scale));
        float half = size / 2.0F;

        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(partialX, partialY, optionalDepth + 0.01);
        Matrix4f matrix = poseStack.last().pose();

        VertexConsumer buffer = renderer.begin(textureId);
        drawCell(buffer, matrix, -half, -half, XaeroIcons.iconU(element), XaeroIcons.iconV(element), size);
        if (element.locked) {
            int lockSize = Math.max(5, size / 2);
            drawCell(buffer, matrix, half - lockSize + 1.0F, half - lockSize + 1.0F,
                    XaeroIcons.LOCK_U, XaeroIcons.LOCK_V, lockSize);
        }

        poseStack.popPose();
        return true;
    }

    private static void drawCell(VertexConsumer buffer, Matrix4f matrix, float x, float y, int u, int v, int size) {
        // w/h = destination size in pixels, tw/th = sampled region in texels (exactly one cell).
        RenderBufferUtil.addTexturedColoredRect(matrix, buffer, x, y, u, v, size, size,
                XaeroIcons.CELL, XaeroIcons.CELL,
                1.0F, 1.0F, 1.0F, 1.0F, (float) XaeroIcons.SHEET);
    }
}
