package com.railswitchmap.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.railswitchmap.RailSwitchConfig;
import com.railswitchmap.RailSwitchMap;
import com.railswitchmap.switchdata.SwitchDirection;
import com.railswitchmap.switchdata.SwitchMarker;
import com.railwayteam.railways.content.switches.TrackSwitch;
import com.railwayteam.railways.content.switches.TrackSwitchBlock;
import com.railwayteam.railways.content.switches.TrackSwitchBlockEntity;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Client-side registry of known track switches.
 *
 * <p>Every {@value #SCAN_INTERVAL_TICKS} ticks the chunks around the player are scanned for
 * {@link TrackSwitchBlockEntity} instances. Their state is mirrored into {@link SwitchMarker}s.
 * Switches in chunks that get unloaded stay in the store as "remembered" entries (last known
 * state) and are written to {@code <gameDir>/railswitchmap/cache/<world>.json} so that they
 * can still be drawn on the world map later.</p>
 */
public final class SwitchStore {
    private static final SwitchStore INSTANCE = new SwitchStore();
    private static final int SCAN_INTERVAL_TICKS = 10;
    private static final int SAVE_INTERVAL_TICKS = 1200;
    /** How long an optimistic client-side state wins over a not-yet-updated block entity. */
    private static final long OPTIMISTIC_WINDOW_MS = 2000L;

    private final Map<ResourceKey<Level>, Map<BlockPos, SwitchMarker>> byDimension = new HashMap<>();
    private final Set<BlockPos> seenScratch = new HashSet<>();

    private String worldKey;
    private ResourceKey<Level> lastScannedDimension;
    private boolean dirty;
    private int tickCounter;
    private int saveCounter;

    private SwitchStore() {
    }

    public static SwitchStore get() {
        return INSTANCE;
    }

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    public void onLogin(Minecraft mc) {
        reset();
        this.worldKey = WorldIdentity.currentKey(mc);
        load();
    }

    public void onLogout() {
        if (this.worldKey != null) {
            save();
        }
        reset();
    }

    private void reset() {
        this.byDimension.clear();
        this.worldKey = null;
        this.lastScannedDimension = null;
        this.dirty = false;
        this.tickCounter = 0;
        this.saveCounter = 0;
    }

    public void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) {
            return;
        }
        if (this.worldKey == null) {
            this.worldKey = WorldIdentity.currentKey(mc);
            load();
        }
        if ((this.tickCounter++ % SCAN_INTERVAL_TICKS) == 0) {
            scan(level, player);
            if (++this.saveCounter >= SAVE_INTERVAL_TICKS / SCAN_INTERVAL_TICKS) {
                this.saveCounter = 0;
                if (this.dirty) {
                    save();
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Queries used by the map integrations
    // ------------------------------------------------------------------

    /** Snapshot of all switches known for a dimension, optionally including unloaded ones. */
    public List<SwitchMarker> markersIn(ResourceKey<Level> dimension, boolean includeRemembered) {
        Map<BlockPos, SwitchMarker> map = this.byDimension.get(dimension);
        if (map == null || map.isEmpty()) {
            return List.of();
        }
        if (includeRemembered) {
            return new ArrayList<>(map.values());
        }
        List<SwitchMarker> live = new ArrayList<>();
        for (SwitchMarker marker : map.values()) {
            if (marker.loaded) {
                live.add(marker);
            }
        }
        return live;
    }

    public SwitchMarker find(ResourceKey<Level> dimension, BlockPos pos) {
        Map<BlockPos, SwitchMarker> map = this.byDimension.get(dimension);
        return map == null ? null : map.get(pos);
    }

    /** Applies the state reported by the server after a toggle request. */
    public void applyServerState(ResourceKey<Level> dimension, BlockPos pos, SwitchDirection direction, Boolean locked) {
        SwitchMarker marker = find(dimension, pos);
        if (marker == null) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean changed = false;
        if (direction != null && marker.direction != direction) {
            marker.direction = direction;
            marker.optimisticUntil = now + OPTIMISTIC_WINDOW_MS;
            changed = true;
        }
        if (locked != null && marker.locked != locked) {
            marker.locked = locked;
            changed = true;
        }
        if (changed) {
            marker.lastSeen = now;
            this.dirty = true;
        }
    }

    // ------------------------------------------------------------------
    // Scanning
    // ------------------------------------------------------------------

    private void scan(ClientLevel level, LocalPlayer player) {
        ResourceKey<Level> dimension = level.dimension();
        if (this.lastScannedDimension != null && !this.lastScannedDimension.equals(dimension)) {
            // Chunks of the previous dimension are no longer loaded on the client.
            Map<BlockPos, SwitchMarker> previous = this.byDimension.get(this.lastScannedDimension);
            if (previous != null) {
                for (SwitchMarker marker : previous.values()) {
                    if (marker.loaded) {
                        marker.loaded = false;
                        this.dirty = true;
                    }
                }
            }
        }
        this.lastScannedDimension = dimension;

        Map<BlockPos, SwitchMarker> markers = this.byDimension.computeIfAbsent(dimension, key -> new HashMap<>());
        Set<BlockPos> seen = this.seenScratch;
        seen.clear();

        int radius = Minecraft.getInstance().options.getEffectiveRenderDistance() + 3;
        int centerX = player.chunkPosition().x;
        int centerZ = player.chunkPosition().z;
        ChunkSource chunks = level.getChunkSource();
        long now = System.currentTimeMillis();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                LevelChunk chunk = chunks.getChunkNow(centerX + dx, centerZ + dz);
                if (chunk == null) {
                    continue;
                }
                Map<BlockPos, BlockEntity> blockEntities = chunk.getBlockEntities();
                if (blockEntities.isEmpty()) {
                    continue;
                }
                for (BlockEntity blockEntity : blockEntities.values()) {
                    if (blockEntity instanceof TrackSwitchBlockEntity switchEntity) {
                        BlockPos pos = switchEntity.getBlockPos();
                        seen.add(pos);
                        SwitchMarker marker = markers.get(pos);
                        if (marker == null) {
                            marker = new SwitchMarker(dimension, pos.immutable());
                            markers.put(marker.pos, marker);
                            this.dirty = true;
                        }
                        updateFromBlockEntity(marker, switchEntity, now);
                    }
                }
            }
        }

        // Reconcile markers that were not seen during this scan.
        Iterator<Map.Entry<BlockPos, SwitchMarker>> iterator = markers.entrySet().iterator();
        while (iterator.hasNext()) {
            SwitchMarker marker = iterator.next().getValue();
            if (seen.contains(marker.pos) || !marker.loaded) {
                continue;
            }
            if (chunks.hasChunk(marker.pos.getX() >> 4, marker.pos.getZ() >> 4)) {
                // The chunk is still loaded, so the switch was broken.
                iterator.remove();
            } else {
                // Chunk unloaded: keep the marker as a remembered entry.
                marker.loaded = false;
            }
            this.dirty = true;
        }
    }

    private void updateFromBlockEntity(SwitchMarker marker, TrackSwitchBlockEntity switchEntity, long now) {
        BlockState state = switchEntity.getBlockState();
        Direction facing = state.hasProperty(TrackSwitchBlock.FACING) ? state.getValue(TrackSwitchBlock.FACING) : Direction.NORTH;
        boolean brass = state.getBlock() instanceof TrackSwitchBlock switchBlock && switchBlock.isAutomatic();
        boolean locked = state.hasProperty(TrackSwitchBlock.LOCKED) && state.getValue(TrackSwitchBlock.LOCKED);
        SwitchDirection direction = SwitchDirection.fromState(switchEntity.getState());

        boolean changed = false;
        if (marker.facing != facing) {
            marker.facing = facing;
            changed = true;
        }
        if (marker.brass != brass) {
            marker.brass = brass;
            changed = true;
        }
        if (marker.locked != locked) {
            marker.locked = locked;
            changed = true;
        }
        TrackSwitch trackSwitch = switchEntity.getSwitch();
        if (trackSwitch != null) {
            boolean exitStraight = trackSwitch.hasStraightExit();
            boolean exitLeft = trackSwitch.hasLeftExit();
            boolean exitRight = trackSwitch.hasRightExit();
            if (marker.exitStraight != exitStraight || marker.exitLeft != exitLeft || marker.exitRight != exitRight) {
                marker.exitStraight = exitStraight;
                marker.exitLeft = exitLeft;
                marker.exitRight = exitRight;
                changed = true;
            }
        }
        if (now >= marker.optimisticUntil) {
            marker.optimisticUntil = 0L;
            if (marker.direction != direction) {
                marker.direction = direction;
                changed = true;
            }
        }
        if (!marker.loaded) {
            // Just (re)entered the loaded area: always accept the live state.
            marker.loaded = true;
            marker.optimisticUntil = 0L;
            if (marker.direction != direction) {
                marker.direction = direction;
            }
            changed = true;
        }
        if (changed) {
            marker.lastSeen = now;
            this.dirty = true;
        }
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    private Path cacheFile() {
        return FMLPaths.GAMEDIR.get().resolve("railswitchmap").resolve("cache").resolve(this.worldKey + ".json");
    }

    public void save() {
        if (this.worldKey == null) {
            return;
        }
        try {
            Path file = cacheFile();
            Files.createDirectories(file.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            JsonArray switches = new JsonArray();
            for (Map.Entry<ResourceKey<Level>, Map<BlockPos, SwitchMarker>> dimensionEntry : this.byDimension.entrySet()) {
                String dimensionId = dimensionEntry.getKey().location().toString();
                for (SwitchMarker marker : dimensionEntry.getValue().values()) {
                    JsonObject json = new JsonObject();
                    json.addProperty("dim", dimensionId);
                    json.addProperty("x", marker.pos.getX());
                    json.addProperty("y", marker.pos.getY());
                    json.addProperty("z", marker.pos.getZ());
                    json.addProperty("facing", marker.facing.getName());
                    json.addProperty("brass", marker.brass);
                    json.addProperty("direction", marker.direction.key());
                    json.addProperty("locked", marker.locked);
                    json.addProperty("exits", marker.exitsKey());
                    json.addProperty("lastSeen", marker.lastSeen);
                    switches.add(json);
                }
            }
            root.add("switches", switches);

            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, root.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            this.dirty = false;
        } catch (Exception e) {
            RailSwitchMap.LOGGER.error("Failed to save switch cache for {}", this.worldKey, e);
        }
    }

    private void load() {
        if (this.worldKey == null) {
            return;
        }
        Path file = cacheFile();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (element == null || !element.isJsonObject()) {
                return;
            }
            JsonElement switchesElement = element.getAsJsonObject().get("switches");
            if (switchesElement == null || !switchesElement.isJsonArray()) {
                return;
            }
            for (JsonElement switchElement : switchesElement.getAsJsonArray()) {
                if (!switchElement.isJsonObject()) {
                    continue;
                }
                JsonObject json = switchElement.getAsJsonObject();
                ResourceLocation dimensionLocation = ResourceLocation.tryParse(string(json, "dim", ""));
                if (dimensionLocation == null) {
                    continue;
                }
                ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionLocation);
                BlockPos pos = new BlockPos(integer(json, "x", 0), integer(json, "y", 0), integer(json, "z", 0)).immutable();
                Map<BlockPos, SwitchMarker> markers = this.byDimension.computeIfAbsent(dimension, key -> new HashMap<>());
                if (markers.containsKey(pos)) {
                    continue;
                }
                SwitchMarker marker = new SwitchMarker(dimension, pos);
                Direction facing = Direction.byName(string(json, "facing", "north"));
                if (facing != null) {
                    marker.facing = facing;
                }
                marker.brass = bool(json, "brass", false);
                marker.direction = SwitchDirection.fromKey(string(json, "direction", "straight"));
                marker.locked = bool(json, "locked", false);
                marker.setExitsFromKey(string(json, "exits", "SLR"));
                marker.lastSeen = longValue(json, "lastSeen", 0L);
                marker.loaded = false;
                markers.put(pos, marker);
            }
        } catch (Exception e) {
            RailSwitchMap.LOGGER.error("Failed to load switch cache for {}", this.worldKey, e);
        }
    }

    private static String string(JsonObject json, String key, String fallback) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : fallback;
    }

    private static int integer(JsonObject json, String key, int fallback) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsInt() : fallback;
    }

    private static boolean bool(JsonObject json, String key, boolean fallback) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsBoolean() : fallback;
    }

    private static long longValue(JsonObject json, String key, long fallback) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsLong() : fallback;
    }

    /** Exposed for {@code showRemembered} default handling in renderers. */
    public static boolean showRemembered() {
        return RailSwitchConfig.CLIENT.showRemembered.get();
    }
}
