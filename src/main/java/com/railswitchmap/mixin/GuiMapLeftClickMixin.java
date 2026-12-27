package com.railswitchmap.mixin;

import com.railswitchmap.client.SwitchActions;
import com.railswitchmap.switchdata.SwitchMarker;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.element.HoveredMapElementHolder;
import xaero.map.gui.GuiMap;

/**
 * Adds direct left click switching on Xaero's World Map:
 * left click on a switch icon = switch right (like a plain right click in the world),
 * shift + left click = switch left (like shift + right click in the world).
 *
 * <p>Xaero's map element API only dispatches right clicks to elements (via the context menu),
 * so this small injection into {@code GuiMap#mapClicked} handles the left button. The right
 * button path is untouched.</p>
 */
@Mixin(value = GuiMap.class, remap = false)
public abstract class GuiMapLeftClickMixin {
    @Shadow
    private HoveredMapElementHolder<?, ?> viewed;

    @Inject(method = "mapClicked", at = @At("HEAD"), cancellable = true, remap = false)
    private void railswitchmap$onLeftClick(int button, int x, int y, CallbackInfo ci) {
        if (button != 0) {
            return;
        }
        HoveredMapElementHolder<?, ?> hovered = this.viewed;
        if (hovered != null && hovered.getElement() instanceof SwitchMarker marker) {
            SwitchActions.toggleFromMap(marker, Screen.hasShiftDown());
            ci.cancel();
        }
    }
}
