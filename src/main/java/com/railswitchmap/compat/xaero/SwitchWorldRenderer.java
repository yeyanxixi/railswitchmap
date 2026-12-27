package com.railswitchmap.compat.xaero;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.railswitchmap.RailSwitchConfig;
import com.railswitchmap.switchdata.SwitchMarker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import xaero.map.MapProcessor;
import xaero.map.WorldMapSession;
import xaero.map.element.MapElementRenderer;
import xaero.map.element.render.ElementRenderInfo;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.graphics.CustomRenderTypes;
import xaero.map.graphics.MapRenderHelper;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRenderer;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;
import xaero.map.world.MapDimension;
import xaero.map.world.MapWorld;

/**
 * Draws switch icons on Xaero's World Map through the map element API.
 */
public final class SwitchWorldRenderer extends MapElementRenderer<SwitchMarker, SwitchWorldRenderContext, SwitchWorldRenderer> {
    private final SwitchWorldRenderContext renderContext;

    public SwitchWorldRenderer() {
        this(new SwitchWorldRenderContext(), new SwitchWorldRenderProvider(), new SwitchWorldReader());
    }

    private SwitchWorldRenderer(SwitchWorldRenderContext context, SwitchWorldRenderProvider provider, SwitchWorldReader reader) {
        super(context, provider, reader);
        this.renderContext = context;
    }

    @Override
    public int getOrder() {
        return 150;
    }

    @Override
    public boolean shouldRender(ElementRenderLocation location, boolean shadow) {
        return !shadow && RailSwitchConfig.CLIENT.showOnWorldMap.get();
    }

    @Override
    public void preRender(ElementRenderInfo renderInfo, BufferSource vanillaBufferSource,
                          MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        this.renderContext.iconRenderer = rendererProvider.getRenderer(
                texture -> RenderSystem.setShaderTexture(0, texture),
                MultiTextureRenderTypeRendererProvider::defaultTextureBind,
                CustomRenderTypes.GUI_NEAREST);

        ResourceKey<Level> mapDimId = null;
        double mapDimDiv = 1.0;
        try {
            WorldMapSession session = WorldMapSession.getCurrentSession();
            MapProcessor processor = session == null ? null : session.getMapProcessor();
            MapWorld mapWorld = processor == null ? null : processor.getMapWorld();
            MapDimension dimension = mapWorld == null ? null : mapWorld.getCurrentDimension();
            Minecraft mc = Minecraft.getInstance();
            if (processor != null && mapWorld != null && dimension != null && mc.level != null) {
                mapDimId = mapWorld.getCurrentDimensionId();
                mapDimDiv = dimension.calculateDimDiv(processor.getWorldDimensionTypeRegistry(), mc.level.dimensionType());
            }
        } catch (Throwable ignored) {
            mapDimId = null;
        }
        this.renderContext.mapDimId = mapDimId;
        this.renderContext.mapDimDiv = mapDimDiv;
    }

    @Override
    public void postRender(ElementRenderInfo renderInfo, BufferSource vanillaBufferSource,
                           MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        MultiTextureRenderTypeRenderer renderer = this.renderContext.iconRenderer;
        this.renderContext.iconRenderer = null;
        if (renderer != null) {
            rendererProvider.draw(renderer);
        }
    }

    @Override
    public void renderElementShadow(SwitchMarker element, boolean hovered, float optionalScale, double partialX, double partialY,
                                    ElementRenderInfo renderInfo, GuiGraphics guiGraphics, BufferSource vanillaBufferSource,
                                    MultiTextureRenderTypeRendererProvider rendererProvider) {
        // Icons are drawn bright, no drop shadow pass.
    }

    @Override
    public boolean renderElement(SwitchMarker element, boolean hovered, double optionalDepth, float optionalScale,
                                 double partialX, double partialY, ElementRenderInfo renderInfo, GuiGraphics guiGraphics,
                                 BufferSource vanillaBufferSource, MultiTextureRenderTypeRendererProvider rendererProvider) {
        MultiTextureRenderTypeRenderer renderer = this.renderContext.iconRenderer;
        if (renderer == null) {
            return false;
        }
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        int textureId = textureManager.getTexture(XaeroIcons.ATLAS).getId();

        float scale = RailSwitchConfig.CLIENT.iconScale.get().floatValue() * XaeroIcons.WORLD_SCALE;
        if (hovered) {
            scale *= 1.15F;
        }
        int size = Math.max(8, Math.round(XaeroIcons.CELL * scale));
        float half = size / 2.0F;

        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(partialX, partialY, optionalDepth + 0.02);
        Matrix4f matrix = poseStack.last().pose();

        // width/height = destination size in pixels, tW/tH = sampled region in texels (exactly one cell).
        MapRenderHelper.blitIntoMultiTextureRenderer(matrix, renderer,
                -half, -half, XaeroIcons.iconU(element), XaeroIcons.iconV(element), size, size,
                XaeroIcons.CELL, XaeroIcons.CELL,
                1.0F, 1.0F, 1.0F, 1.0F, XaeroIcons.SHEET, XaeroIcons.SHEET, textureId);

        if (element.locked) {
            int lockSize = Math.max(8, size / 2);
            MapRenderHelper.blitIntoMultiTextureRenderer(matrix, renderer,
                    half - lockSize + 3.0F, half - lockSize + 3.0F,
                    XaeroIcons.LOCK_U, XaeroIcons.LOCK_V, lockSize, lockSize,
                    XaeroIcons.CELL, XaeroIcons.CELL,
                    1.0F, 1.0F, 1.0F, 1.0F, XaeroIcons.SHEET, XaeroIcons.SHEET, textureId);
        }

        poseStack.popPose();
        return false;
    }

    // ------------------------------------------------------------------
    // Legacy MapElementRenderer entry points (kept for compatibility with
    // older Xaero versions that still call the index based methods).
    // ------------------------------------------------------------------

    @Override
    public boolean shouldRender(int location, boolean shadow) {
        return !shadow && RailSwitchConfig.CLIENT.showOnWorldMap.get();
    }

    @Override
    public void beforeRender(int location, Minecraft mc, GuiGraphics guiGraphics, double cameraX, double cameraZ,
                             double mouseX, double mouseZ, float brightness, double scale, double screenSizeBasedScale,
                             TextureManager textureManager, Font fontRenderer, BufferSource vanillaBufferSource,
                             MultiTextureRenderTypeRendererProvider rendererProvider, boolean pre) {
        this.preRender(null, vanillaBufferSource, rendererProvider, pre);
    }

    @Override
    public void afterRender(int location, Minecraft mc, GuiGraphics guiGraphics, double cameraX, double cameraZ,
                            double mouseX, double mouseZ, float brightness, double scale, double screenSizeBasedScale,
                            TextureManager textureManager, Font fontRenderer, BufferSource vanillaBufferSource,
                            MultiTextureRenderTypeRendererProvider rendererProvider, boolean pre) {
        this.postRender(null, vanillaBufferSource, rendererProvider, pre);
    }

    @Override
    public void renderElementPre(int location, SwitchMarker element, boolean hovered, Minecraft mc, GuiGraphics guiGraphics,
                                 double cameraX, double cameraZ, double mouseX, double mouseZ, float brightness, double scale,
                                 double screenSizeBasedScale, TextureManager textureManager, Font fontRenderer,
                                 BufferSource vanillaBufferSource, MultiTextureRenderTypeRendererProvider rendererProvider,
                                 float optionalScale, double partialX, double partialY, boolean cave, float partialTicks) {
    }

    @Override
    public boolean renderElement(int location, SwitchMarker element, boolean hovered, Minecraft mc, GuiGraphics guiGraphics,
                                 double cameraX, double cameraZ, double mouseX, double mouseZ, float brightness, double scale,
                                 double screenSizeBasedScale, TextureManager textureManager, Font fontRenderer,
                                 BufferSource vanillaBufferSource, MultiTextureRenderTypeRendererProvider rendererProvider,
                                 int elementIndex, double optionalDepth, float optionalScale, double partialX, double partialY,
                                 boolean cave, float partialTicks) {
        return this.renderElement(element, hovered, optionalDepth, optionalScale, partialX, partialY, null, guiGraphics,
                vanillaBufferSource, rendererProvider);
    }
}
