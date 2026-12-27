package com.railswitchmap.client;

import com.railswitchmap.RailSwitchConfig;
import com.railswitchmap.RailSwitchMap;
import com.railswitchmap.network.ClientPayloadBridge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only entry point: client config and the NeoForge config screen.
 */
@Mod(value = RailSwitchMap.MODID, dist = Dist.CLIENT)
public class RailSwitchMapClient {
    public RailSwitchMapClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, RailSwitchConfig.CLIENT_SPEC);
        ClientPayloadBridge.install(ClientFeedback::handle);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
