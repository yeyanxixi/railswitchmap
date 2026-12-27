package com.railswitchmap.client;

import com.railswitchmap.network.SwitchToggleResultPayload;
import com.railswitchmap.network.SwitchToggleResultPayload.Status;
import com.railswitchmap.switchdata.SwitchDirection;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Handles the server's reply to a map toggle: updates the cached state immediately and shows a
 * short action bar message (success or the reason why nothing happened).
 */
public final class ClientFeedback {
    private ClientFeedback() {
    }

    public static void handle(SwitchToggleResultPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> onResult(payload));
    }

    public static void onResult(SwitchToggleResultPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        SwitchDirection direction = payload.direction();
        Boolean locked = payload.status() == Status.LOCKED ? Boolean.TRUE : null;
        SwitchStore.get().applyServerState(mc.level.dimension(), payload.pos(), direction, locked);

        ChatFormatting color = switch (payload.status()) {
            case OK -> ChatFormatting.GREEN;
            case NO_CHANGE -> ChatFormatting.YELLOW;
            case LOCKED, TOO_FAR, NOT_FOUND, NO_EXIT, DENIED, DISABLED -> ChatFormatting.RED;
        };
        Component message = switch (payload.status()) {
            case OK -> direction != null
                    ? Component.translatable("railswitchmap.feedback.ok", direction.displayName())
                    : Component.translatable("railswitchmap.feedback.ok_plain");
            case NO_CHANGE -> Component.translatable("railswitchmap.feedback.no_change");
            case LOCKED -> Component.translatable("railswitchmap.feedback.locked");
            case TOO_FAR -> Component.translatable("railswitchmap.feedback.too_far");
            case NOT_FOUND -> Component.translatable("railswitchmap.feedback.not_found");
            case NO_EXIT -> Component.translatable("railswitchmap.feedback.no_exit");
            case DENIED -> Component.translatable("railswitchmap.feedback.denied");
            case DISABLED -> Component.translatable("railswitchmap.feedback.disabled");
        };
        mc.player.displayClientMessage(message.copy().withStyle(color), true);
    }
}
