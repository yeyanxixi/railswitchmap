package com.railswitchmap;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Configuration specs for RailSwitch Map.
 *
 * <ul>
 *   <li>CLIENT config: what is drawn and how ({@code config/railswitchmap-client.toml})</li>
 *   <li>SERVER config: rules for toggling from the map ({@code serverconfig/railswitchmap-server.toml})</li>
 * </ul>
 */
public final class RailSwitchConfig {
    public static final ModConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;
    public static final ModConfigSpec SERVER_SPEC;
    public static final Server SERVER;

    static {
        Pair<Client, ModConfigSpec> client = new ModConfigSpec.Builder().configure(Client::new);
        CLIENT = client.getLeft();
        CLIENT_SPEC = client.getRight();

        Pair<Server, ModConfigSpec> server = new ModConfigSpec.Builder().configure(Server::new);
        SERVER = server.getLeft();
        SERVER_SPEC = server.getRight();
    }

    private RailSwitchConfig() {
    }

    public static final class Client {
        public final ModConfigSpec.BooleanValue showOnWorldMap;
        public final ModConfigSpec.BooleanValue showOnMinimap;
        public final ModConfigSpec.BooleanValue showRemembered;
        public final ModConfigSpec.DoubleValue iconScale;

        private Client(ModConfigSpec.Builder builder) {
            builder.comment("Client-side display options for RailSwitch Map.").push("display");
            showOnWorldMap = builder
                    .comment("Show track switch icons on Xaero's World Map.")
                    .define("showOnWorldMap", true);
            showOnMinimap = builder
                    .comment("Show track switch icons on Xaero's Minimap.")
                    .define("showOnMinimap", true);
            showRemembered = builder
                    .comment("Keep showing switches whose chunks are not loaded, using their last known state.")
                    .define("showRemembered", true);
            iconScale = builder
                    .comment("Scale of the switch icons. 1.0 = 48x48 GUI pixels on the world map (24x24 on the minimap).")
                    .defineInRange("iconScale", 1.0, 0.5, 3.0);
            builder.pop();
        }
    }

    public static final class Server {
        public final ModConfigSpec.BooleanValue allowToggling;
        public final ModConfigSpec.IntValue maxToggleDistance;

        private Server(ModConfigSpec.Builder builder) {
            builder.comment("Server-side rules for toggling switches from the map.").push("toggling");
            allowToggling = builder
                    .comment("Allow players to toggle track switches from the map.")
                    .define("allowToggling", true);
            maxToggleDistance = builder
                    .comment("Maximum distance in blocks between the player and a switch that may be toggled from the map. 0 = unlimited.")
                    .defineInRange("maxToggleDistance", 0, 0, 30_000_000);
            builder.pop();
        }
    }
}
