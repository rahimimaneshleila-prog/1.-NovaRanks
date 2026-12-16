package com.nova.ranks.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class RankStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, RankData> RANKS = new LinkedHashMap<>();
    private static final Map<UUID, String> ASSIGNMENTS = new HashMap<>();
    private static final Map<UUID, Long> EXPIRATIONS = new HashMap<>();
    private static final Map<UUID, Set<String>> PLAYER_PERMISSIONS = new HashMap<>();
    private static Path file;

    private RankStore() {}
    public static Map<String, RankData> ranks() { return RANKS; }
    public static Map<UUID, String> assignments() { return ASSIGNMENTS; }
    public static Map<UUID, Long> expirations() { return EXPIRATIONS; }
    public static boolean expireIfNeeded(MinecraftServer server, UUID id) {
        Long until = EXPIRATIONS.get(id);
        if (until == null || until > System.currentTimeMillis()) return false;
        ASSIGNMENTS.remove(id);
        EXPIRATIONS.remove(id);
        save(server);
        return true;
    }
    public static long remainingMillis(UUID id) {
        Long until = EXPIRATIONS.get(id);
        return until == null ? -1L : Math.max(0L, until - System.currentTimeMillis());
    }
    public static RankData findRank(String nameOrId) {
        String key = nameOrId == null ? "" : nameOrId.trim().toLowerCase(Locale.ROOT);
        RankData direct = RANKS.get(key);
        if (direct != null) return direct;
        for (RankData rank : RANKS.values()) {
            if (rank.id != null && rank.id.equalsIgnoreCase(key)) return rank;
        }
        return null;
    }
    public static Map<UUID, Set<String>> playerPermissions() { return PLAYER_PERMISSIONS; }
    public static RankData rankOf(UUID id) {
        String key = ASSIGNMENTS.get(id);
        return key == null ? RANKS.get("default") : RANKS.get(key.toLowerCase(Locale.ROOT));
    }
    public static String assignedRank(UUID id) { return ASSIGNMENTS.get(id); }

    public static void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("nova_ranks.json");
        if (!Files.exists(file)) {
            RANKS.clear();
            RANKS.put("default", new RankData("Default", "", "white"));
            save(server);
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            StoreFile data = GSON.fromJson(reader, StoreFile.class);
            RANKS.clear(); ASSIGNMENTS.clear(); EXPIRATIONS.clear(); PLAYER_PERMISSIONS.clear();
            if (data != null && data.ranks != null) RANKS.putAll(data.ranks);
            if (data != null && data.assignments != null) {
                data.assignments.forEach((k, v) -> {
                    try { ASSIGNMENTS.put(UUID.fromString(k), v); }
                    catch (IllegalArgumentException ignored) {}
                });
            }
            if (data != null && data.expirations != null) {
                data.expirations.forEach((k, v) -> {
                    try { EXPIRATIONS.put(UUID.fromString(k), v); }
                    catch (IllegalArgumentException ignored) {}
                });
            }
            if (data != null && data.playerPermissions != null) {
                data.playerPermissions.forEach((k, v) -> {
                    try { PLAYER_PERMISSIONS.put(UUID.fromString(k), new LinkedHashSet<>(v)); }
                    catch (IllegalArgumentException ignored) {}
                });
            }
            RANKS.putIfAbsent("default", new RankData("Default", "", "white"));
            RANKS.replaceAll((k, v) -> {
                if (v.id == null || v.id.isBlank()) v.id = v.name == null ? k : v.name.toLowerCase(Locale.ROOT);
                if (v.permissions == null) v.permissions = new LinkedHashSet<>();
                if (v.parent == null) v.parent = "";
                return v;
            });
        } catch (Exception e) {
            System.err.println("[NOVA Ranks] Could not load data: " + e.getMessage());
            RANKS.putIfAbsent("default", new RankData("Default", "", "white"));
        }
    }

    public static boolean hasPermission(UUID playerId, String node) {
        String wanted = normalize(node);
        Set<String> direct = PLAYER_PERMISSIONS.get(playerId);
        if (matches(direct, wanted)) return true;
        Set<String> visited = new HashSet<>();
        String group = ASSIGNMENTS.getOrDefault(playerId, "default");
        while (group != null && !group.isBlank() && visited.add(group.toLowerCase(Locale.ROOT))) {
            RankData rank = RANKS.get(group.toLowerCase(Locale.ROOT));
            if (rank == null) break;
            if (matches(rank.permissions, wanted)) return true;
            group = rank.parent;
        }
        return false;
    }

    private static boolean matches(Set<String> nodes, String wanted) {
        if (nodes == null) return false;
        for (String raw : nodes) {
            String node = normalize(raw);
            if (node.equals("*") || node.equals(wanted)) return true;
            if (node.endsWith(".*")) {
                String prefix = node.substring(0, node.length() - 1);
                if (wanted.startsWith(prefix)) return true;
            }
        }
        return false;
    }

    private static String normalize(String node) {
        return node == null ? "" : node.trim().toLowerCase(Locale.ROOT);
    }

    public static void save(MinecraftServer server) {
        if (file == null) file = server.getWorldPath(LevelResource.ROOT).resolve("nova_ranks.json");
        StoreFile data = new StoreFile();
        data.ranks = RANKS;
        data.assignments = new HashMap<>();
        data.playerPermissions = new HashMap<>();
        data.expirations = new HashMap<>();
        ASSIGNMENTS.forEach((k, v) -> data.assignments.put(k.toString(), v));
        PLAYER_PERMISSIONS.forEach((k, v) -> data.playerPermissions.put(k.toString(), v));
        EXPIRATIONS.forEach((k, v) -> data.expirations.put(k.toString(), v));
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp)) { GSON.toJson(data, writer); }
            try { Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
            catch (Exception ignored) { Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        } catch (Exception e) {
            System.err.println("[NOVA Ranks] Could not save data: " + e.getMessage());
        }
    }

    private static class StoreFile {
        Map<String, RankData> ranks = new LinkedHashMap<>();
        Map<String, String> assignments = new HashMap<>();
        Map<String, Set<String>> playerPermissions = new HashMap<>();
        Map<String, Long> expirations = new HashMap<>();
    }
}
