package com.railswitchmap.client;

import com.railswitchmap.network.ToggleSwitchPayload;
import com.railswitchmap.network.ToggleSwitchPayload.Action;
import com.railswitchmap.switchdata.SwitchMarker;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client-side entry points for switching a track switch from the map.
 */
public final class SwitchActions {
    private SwitchActions() {
    }

    /**
     * Direct click on a map icon: plain click behaves like a right click in the world
     * (switch towards the right), shift + click behaves like shift + right click (towards the left).
     */
    public static void toggleFromMap(SwitchMarker marker, boolean reverse) {
        requestToggle(marker, reverse ? Action.CYCLE_LEFT : Action.CYCLE_RIGHT);
    }

    public static void requestToggle(SwitchMarker marker, Action action) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (!marker.dimension.equals(mc.level.dimension())) {
            mc.player.displayClientMessage(
                    Component.translatable("railswitchmap.feedback.wrong_dimension").withStyle(ChatFormatting.RED), true);
            return;
        }
        ClientPacketListener connection = mc.getConnection();
        if (connection == null || !connection.hasChannel(ToggleSwitchPayload.TYPE)) {
            // The server does not have RailSwitch Map installed (or is still handshaking).
            mc.player.displayClientMessage(
                    Component.translatable("railswitchmap.feedback.no_server").withStyle(ChatFormatting.RED), true);
            return;
        }
        PacketDistributor.sendToServer(new ToggleSwitchPayload(marker.pos, action));
    }
}
