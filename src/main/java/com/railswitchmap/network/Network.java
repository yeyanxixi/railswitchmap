package com.railswitchmap.network;

import com.railswitchmap.RailSwitchMap;
import com.railswitchmap.server.ServerSwitchHandler;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Payload registration. The handlers themselves only run on their respective side,
 * so the client-bound handler is never invoked on a dedicated server.
 */
@EventBusSubscriber(modid = RailSwitchMap.MODID)
public final class Network {
    private Network() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ToggleSwitchPayload.TYPE, ToggleSwitchPayload.STREAM_CODEC, ServerSwitchHandler::handle);
        registrar.playToClient(SwitchToggleResultPayload.TYPE, SwitchToggleResultPayload.STREAM_CODEC, ClientPayloadBridge::handle);
    }
}
