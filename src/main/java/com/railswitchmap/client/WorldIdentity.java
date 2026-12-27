package com.railswitchmap.client;

import net.minecraft.client.Minecraft;

/**
 * Stable identifier for the world currently joined, used to name the per-world switch cache file.
 */
public final class WorldIdentity {
    private WorldIdentity() {
    }

    public static String currentKey(Minecraft mc) {
        if (mc.getSingleplayerServer() != null) {
            String folder = mc.getSingleplayerServer()
                    .getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                    .getFileName()
                    .toString();
            return "sp_" + sanitize(folder);
        }
        if (mc.getCurrentServer() != null) {
            return "mp_" + sanitize(mc.getCurrentServer().ip);
        }
        return "unknown";
    }

    private static String sanitize(String value) {
        if (value == null || value.isEmpty()) {
            return "unknown";
        }
        String cleaned = value.replaceAll("[^A-Za-z0-9._-]", "_");
        return cleaned.length() > 80 ? cleaned.substring(0, 80) : cleaned;
    }
}
