package com.egeknowledge.save;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Isolated per-world persistence. All data lives under
 * {@code <world>/egeknowledge/players/<uuid>.json} and is never mixed with
 * vanilla saves or other mods. Loads are lazy, saves are atomic (temp file +
 * move). Access is synchronised because it can be touched from the server
 * thread and, during shutdown, from the save hook.
 */
public final class DataManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path rootDir;
    private final Map<UUID, PlayerData> cache = new LinkedHashMap<>();
    private final Map<UUID, Boolean> dirty = new LinkedHashMap<>();

    public DataManager(Path worldRoot) {
        this.rootDir = worldRoot.resolve("egeknowledge").resolve("players");
        try {
            Files.createDirectories(rootDir);
        } catch (IOException ignored) {
        }
    }

    private Path fileFor(UUID id) {
        return rootDir.resolve(id.toString() + ".json");
    }

    public synchronized PlayerData getOrCreate(UUID id) {
        PlayerData d = cache.get(id);
        if (d != null) return d;
        Path file = fileFor(id);
        if (Files.isRegularFile(file)) {
            try {
                String json = Files.readString(file, StandardCharsets.UTF_8);
                d = GSON.fromJson(json, PlayerData.class);
            } catch (Exception ignored) {
                d = null;
            }
        }
        if (d == null) d = new PlayerData();
        d.ensureDefaults();
        cache.put(id, d);
        return d;
    }

    public synchronized PlayerData get(UUID id) {
        return cache.get(id);
    }

    public synchronized void markDirty(UUID id) {
        dirty.put(id, Boolean.TRUE);
    }

    public synchronized void save(UUID id) {
        PlayerData d = cache.get(id);
        if (d == null) return;
        Path file = fileFor(id);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(tmp, GSON.toJson(d), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomic) {
                Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
        }
        dirty.remove(id);
    }

    public synchronized void saveAll() {
        for (UUID id : cache.keySet()) save(id);
    }

    public synchronized void saveIfDirty() {
        for (UUID id : new java.util.ArrayList<>(dirty.keySet())) {
            if (Boolean.TRUE.equals(dirty.get(id))) save(id);
        }
    }

    public synchronized void reset(UUID id) {
        PlayerData d = getOrCreate(id);
        d.resetStatistics();
        markDirty(id);
        save(id);
    }

    public synchronized void forget(UUID id) {
        // keep the cached data until shutdown but ensure a final save happened
        if (cache.containsKey(id)) save(id);
    }
}
