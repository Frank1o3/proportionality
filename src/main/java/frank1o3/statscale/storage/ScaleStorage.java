package frank1o3.statscale.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import frank1o3.statscale.Proportionality;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Persists player scale values (and freeze state) in a single JSON file
 * located at {@code <world>/data/proportionality_scales.json}.
 *
 * <p>
 * Layout on disk:
 *
 * <pre>
 * {
 *   "550e8400-e29b-41d4-a716-446655440000":
 *     { "scale": 3.5, "frozen": false, "lastSeenEpochMillis": 1770000000000 }
 * }
 * </pre>
 *
 * <p>
 * All public methods are called from the server thread. No additional
 * synchronisation is required for a single-threaded Minecraft server tick loop.
 */
public final class ScaleStorage {

    // -------------------------------------------------------------------------
    // Constants
    // -------------------------------------------------------------------------

    public static final double DEFAULT_SCALE = 1.0;
    private final AtomicBoolean dirty = new AtomicBoolean(false);
    private final AtomicBoolean saveScheduled = new AtomicBoolean(false);
    private final ExecutorService saveExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "proportionality-save");
        thread.setDaemon(true);
        return thread;
    });
    private static final String FILE_NAME = "proportionality_scales.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // -------------------------------------------------------------------------
    // Data record
    // -------------------------------------------------------------------------

    /**
     * A player's persisted scale plus whether an operator has frozen it against
     * further self-service changes via {@code /scale set} or the scale screen.
     */
    public record PlayerScaleData(double scale, boolean frozen, long lastSeenEpochMillis) {
        public static final PlayerScaleData DEFAULT = new PlayerScaleData(DEFAULT_SCALE, false, 0L);
    }

    // -------------------------------------------------------------------------
    // State
    // -------------------------------------------------------------------------

    private final Map<UUID, PlayerScaleData> data = new ConcurrentHashMap<>();
    private final Path filePath;

    // -------------------------------------------------------------------------
    // Construction
    // -------------------------------------------------------------------------

    public ScaleStorage(MinecraftServer server) {
        Path dataDir = server.getWorldPath(LevelResource.ROOT).resolve("data");
        this.filePath = dataDir.resolve(FILE_NAME);
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    /**
     * Reads the JSON file from disk into the in-memory map. Called once when the
     * server starts. Safe to call even if the file does not yet exist.
     *
     * <p>
     * Also transparently migrates the old pre-freeze format, where each entry
     * was a bare number instead of an object, so existing worlds don't lose
     * their saved scales when upgrading.
     */
    public void load() {
        data.clear();

        if (!Files.exists(filePath)) {
            Proportionality.LOGGER.info("[Proportionality] No scale data file found at {}; starting fresh.", filePath);
            return;
        }

        boolean[] migrated = { false };
        long migrationTimestamp = System.currentTimeMillis();
        try (Reader reader = Files.newBufferedReader(filePath)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            root.entrySet().forEach(entry -> {
                try {
                    UUID uuid = UUID.fromString(entry.getKey());
                    JsonElement value = entry.getValue();

                    PlayerScaleData parsed;
                    if (value.isJsonPrimitive()) {
                        // Legacy format: bare number, never frozen or timestamped.
                        parsed = new PlayerScaleData(value.getAsDouble(), false, migrationTimestamp);
                        migrated[0] = true;
                    } else {
                        JsonObject obj = value.getAsJsonObject();
                        double scale = obj.has("scale") ? obj.get("scale").getAsDouble() : DEFAULT_SCALE;
                        boolean frozen = obj.has("frozen") && obj.get("frozen").getAsBoolean();
                        long lastSeen = obj.has("lastSeenEpochMillis")
                                ? obj.get("lastSeenEpochMillis").getAsLong()
                                : migrationTimestamp;
                        migrated[0] |= !obj.has("lastSeenEpochMillis");
                        parsed = new PlayerScaleData(scale, frozen, lastSeen);
                    }
                    validateScale(parsed.scale());
                    data.put(uuid, parsed);
                } catch (IllegalArgumentException | IllegalStateException e) {
                    Proportionality.LOGGER.warn(
                            "[Proportionality] Skipping malformed entry '{}' in scale data file.", entry.getKey());
                }
            });
            if (migrated[0]) {
                dirty.set(true);
            }
            Proportionality.LOGGER.info("[Proportionality] Loaded scale data for {} player(s).", data.size());
        } catch (IOException e) {
            Proportionality.LOGGER.error("[Proportionality] Failed to read scale data file: {}", e.getMessage());
        }
    }

    /** Writes the current in-memory map back to disk. */
    public void save() {
        saveSnapshot(new HashMap<>(data));
    }

    private void saveSnapshot(Map<UUID, PlayerScaleData> snapshot) {
        try {
            Files.createDirectories(filePath.getParent());
        } catch (IOException e) {
            Proportionality.LOGGER.error("[Proportionality] Could not create data directory: {}", e.getMessage());
            return;
        }

        JsonObject root = new JsonObject();
        snapshot.forEach((uuid, value) -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("scale", value.scale());
            entry.addProperty("frozen", value.frozen());
            entry.addProperty("lastSeenEpochMillis", value.lastSeenEpochMillis());
            root.add(uuid.toString(), entry);
        });

        try (Writer writer = Files.newBufferedWriter(filePath)) {
            GSON.toJson(root, writer);
        } catch (IOException e) {
            Proportionality.LOGGER.error("[Proportionality] Failed to write scale data file: {}", e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Data access
    // -------------------------------------------------------------------------

    /**
     * Returns the saved scale + freeze state for the given player, defaulting if
     * absent.
     */
    public PlayerScaleData get(UUID uuid) {
        return data.getOrDefault(uuid, PlayerScaleData.DEFAULT);
    }

    public double getScale(UUID uuid) {
        return get(uuid).scale();
    }

    public boolean isFrozen(UUID uuid) {
        return get(uuid).frozen();
    }

    public boolean setScale(UUID uuid, double scale) {
        validateScale(scale);
        if (isFrozen(uuid)) {
            return false;
        }
        data.put(uuid, new PlayerScaleData(scale, false, System.currentTimeMillis()));
        dirty.set(true);
        return true;
    }

    public void adminSetScale(UUID uuid, double scale, boolean frozen) {
        validateScale(scale);
        data.put(uuid, new PlayerScaleData(scale, frozen, System.currentTimeMillis()));
        dirty.set(true);
    }

    public void setFrozen(UUID uuid, boolean frozen) {
        PlayerScaleData current = get(uuid);
        data.put(uuid, new PlayerScaleData(current.scale(), frozen, System.currentTimeMillis()));
        dirty.set(true);
    }

    /**
     * Refreshes the activity timestamp for an existing scale entry. Players who
     * have never had scale data do not create an entry merely by joining.
     */
    public PlayerScaleData touch(UUID uuid) {
        PlayerScaleData current = data.get(uuid);
        if (current == null) {
            return PlayerScaleData.DEFAULT;
        }

        PlayerScaleData updated = new PlayerScaleData(current.scale(), current.frozen(), System.currentTimeMillis());
        data.put(uuid, updated);
        dirty.set(true);
        return updated;
    }

    /**
     * Removes entries for players inactive longer than the configured retention
     * period. A non-positive value disables cleanup.
     *
     * @return the number of removed scale entries
     */
    public int cleanupExpired(int retentionDays) {
        if (retentionDays <= 0) {
            return 0;
        }

        long retentionMillis = retentionDays * 24L * 60L * 60L * 1000L;
        long cutoff = System.currentTimeMillis() - retentionMillis;
        int removed = 0;
        Iterator<Map.Entry<UUID, PlayerScaleData>> entries = data.entrySet().iterator();
        while (entries.hasNext()) {
            if (entries.next().getValue().lastSeenEpochMillis() < cutoff) {
                entries.remove();
                removed++;
            }
        }
        if (removed > 0) {
            dirty.set(true);
        }
        return removed;
    }

    private static void validateScale(double scale) {
        if (!Double.isFinite(scale) || scale <= 0) {
            throw new IllegalArgumentException("Scale must be positive and finite");
        }
    }

    /** Writes to disk only if something changed since the last save. */
    public void saveIfDirty() {
        if (!dirty.get()) {
            return;
        }
        if (!saveScheduled.compareAndSet(false, true)) {
            return;
        }

        saveExecutor.execute(() -> {
            try {
                if (!dirty.compareAndSet(true, false)) {
                    return;
                }
                saveSnapshot(new HashMap<>(data));
            } finally {
                saveScheduled.set(false);
                if (dirty.get()) {
                    saveIfDirty();
                }
            }
        });
    }

    public void close() {
        saveExecutor.shutdown();
        try {
            saveExecutor.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
