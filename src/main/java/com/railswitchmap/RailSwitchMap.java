package com.railswitchmap;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * RailSwitch Map - shows Create: Steam 'n' Rails track switches on Xaero's World Map and
 * Minimap and lets the player switch them directly from the map.
 *
 * <p>Common entry point: registered on both the physical client and a dedicated server.
 * Client-only wiring lives in {@code com.railswitchmap.client.RailSwitchMapClient}.</p>
 */
@Mod(RailSwitchMap.MODID)
public class RailSwitchMap {
    public static final String MODID = "railswitchmap";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RailSwitchMap(IEventBus modBus, ModContainer container) {
        // Server-side rules (whether toggling is allowed, maximum distance, ...).
        container.registerConfig(ModConfig.Type.SERVER, RailSwitchConfig.SERVER_SPEC);
    }
}
