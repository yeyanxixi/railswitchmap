package com.railswitchmap.network;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;

/**
 * Indirection between payload registration (runs on both physical sides) and the client-only
 * handler, so that client classes are never loaded on a dedicated server.
 *
 * <p>The handler is installed by {@code RailSwitchMapClient}; on a dedicated server the
 * no-op default stays in place and is never invoked anyway, because the payload is only ever
 * sent to clients.</p>
 */
public final class ClientPayloadBridge {
    private static volatile IPayloadHandler<SwitchToggleResultPayload> handler = (payload, context) -> {
    };

    private ClientPayloadBridge() {
    }

    public static void install(IPayloadHandler<SwitchToggleResultPayload> clientHandler) {
        handler = clientHandler;
    }

    public static void handle(SwitchToggleResultPayload payload, IPayloadContext context) {
        handler.handle(payload, context);
    }
}
