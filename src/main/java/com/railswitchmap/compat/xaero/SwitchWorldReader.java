package com.railswitchmap.compat.xaero;

import com.railswitchmap.RailSwitchConfig;
import com.railswitchmap.client.SwitchActions;
import com.railswitchmap.network.ToggleSwitchPayload;
import com.railswitchmap.switchdata.SwitchDirection;
import com.railswitchmap.switchdata.SwitchMarker;
import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.level.Level;
import xaero.map.element.MapElementReader;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.gui.IRightClickableElement;
import xaero.map.gui.dropdown.rightclick.RightClickOption;

/**
 * Geometry, hover detection and right click menu for switch markers on the world map.
 */
public final class SwitchWorldReader extends MapElementReader<SwitchMarker, SwitchWorldRenderContext, SwitchWorldRenderer> {
    @Override
    public boolean isHidden(SwitchMarker element, SwitchWorldRenderContext context) {
        return context.mapDimId == null || !element.dimension.equals(context.mapDimId);
    }

    @Override
    public double getRenderX(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        double x = element.pos.getX() + 0.5;
        return inPlayerDimension(element) ? x : x * context.mapDimDiv;
    }

    @Override
    public double getRenderY(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return element.pos.getY() + 0.5;
    }

    @Override
    public double getRenderZ(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        double z = element.pos.getZ() + 0.5;
        return inPlayerDimension(element) ? z : z * context.mapDimDiv;
    }

    private static boolean inPlayerDimension(SwitchMarker element) {
        Level level = Minecraft.getInstance().level;
        return level != null && level.dimension().equals(element.dimension);
    }

    private static int halfBox() {
        double size = XaeroIcons.CELL * RailSwitchConfig.CLIENT.iconScale.get() * XaeroIcons.WORLD_SCALE;
        return (int) Math.ceil(size * 0.575) + 4;
    }

    @Override
    public int getInteractionBoxLeft(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return -halfBox();
    }

    @Override
    public int getInteractionBoxRight(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return halfBox();
    }

    @Override
    public int getInteractionBoxTop(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return -halfBox();
    }

    @Override
    public int getInteractionBoxBottom(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return halfBox();
    }

    @Override
    public int getRenderBoxLeft(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return -halfBox() - 4;
    }

    @Override
    public int getRenderBoxRight(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return halfBox() + 4;
    }

    @Override
    public int getRenderBoxTop(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return -halfBox() - 4;
    }

    @Override
    public int getRenderBoxBottom(SwitchMarker element, SwitchWorldRenderContext context, float partialTicks) {
        return halfBox() + 4;
    }

    @Override
    public int getLeftSideLength(SwitchMarker element, Minecraft mc) {
        return 9 + mc.font.width(this.getMenuName(element));
    }

    @Override
    public String getMenuName(SwitchMarker element) {
        return XaeroIcons.displayName(element);
    }

    @Override
    public String getFilterName(SwitchMarker element) {
        return this.getMenuName(element);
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

    @Override
    public boolean isInteractable(ElementRenderLocation location, SwitchMarker element) {
        return true;
    }

    @Override
    public boolean isRightClickValid(SwitchMarker element) {
        return true;
    }

    @Override
    public ArrayList<RightClickOption> getRightClickOptions(final SwitchMarker element, IRightClickableElement target) {
        ArrayList<RightClickOption> options = new ArrayList<>();

        // Title: block name.
        options.add(new RightClickOption(XaeroIcons.displayName(element), options.size(), target) {
            @Override
            public void onAction(Screen screen) {
            }
        });

        // Status: current route (+ lock notice).
        Component status = Component.translatable("railswitchmap.menu.status", element.direction.displayName());
        if (element.locked) {
            status = status.copy().append(Component.translatable("railswitchmap.menu.locked_suffix"));
        }
        final String statusLine = status.getString();
        options.add(new RightClickOption(statusLine, Style.EMPTY.withColor(ChatFormatting.GRAY), options.size(), target) {
            @Override
            public void onAction(Screen screen) {
            }
        });

        // Which exits this switch actually has.
        final String exitsLine = Component.translatable("railswitchmap.menu.exits", exitsText(element)).getString();
        options.add(new RightClickOption(exitsLine, Style.EMPTY.withColor(ChatFormatting.GRAY), options.size(), target) {
            @Override
            public void onAction(Screen screen) {
            }
        });

        // Cycling mirrors the in-world right click / shift + right click and always picks the next
        // existing exit, so it stays available as long as the switch is not locked.
        addToggleOption(options, element, target, "railswitchmap.menu.cycle_right",
                ToggleSwitchPayload.Action.CYCLE_RIGHT, null);
        addToggleOption(options, element, target, "railswitchmap.menu.cycle_left",
                ToggleSwitchPayload.Action.CYCLE_LEFT, null);
        // Direct routes are greyed out (inactive) when the switch has no such exit or is locked.
        addToggleOption(options, element, target, "railswitchmap.menu.set_straight",
                ToggleSwitchPayload.Action.SET_STRAIGHT, SwitchDirection.STRAIGHT);
        addToggleOption(options, element, target, "railswitchmap.menu.set_left",
                ToggleSwitchPayload.Action.SET_LEFT, SwitchDirection.LEFT);
        addToggleOption(options, element, target, "railswitchmap.menu.set_right",
                ToggleSwitchPayload.Action.SET_RIGHT, SwitchDirection.RIGHT);
        return options;
    }

    /** "Straight / Left / Right" listing only the exits the switch actually has. */
    private static String exitsText(SwitchMarker element) {
        StringBuilder builder = new StringBuilder();
        for (SwitchDirection direction : SwitchDirection.values()) {
            if (!element.hasExit(direction)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(" / ");
            }
            builder.append(direction.displayName().getString());
        }
        return builder.length() == 0 ? "-" : builder.toString();
    }

    private static void addToggleOption(ArrayList<RightClickOption> options, final SwitchMarker element,
                                        IRightClickableElement target, String translationKey,
                                        final ToggleSwitchPayload.Action action,
                                        SwitchDirection requiredExit) {
        RightClickOption option = new RightClickOption(translationKey, options.size(), target) {
            @Override
            public void onAction(Screen screen) {
                SwitchActions.requestToggle(element, action);
            }
        };
        boolean available = !element.locked && (requiredExit == null || element.hasExit(requiredExit));
        if (!available) {
            option.setActive(false);
        }
        options.add(option);
    }
}
