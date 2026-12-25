package com.neonserpent.network;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-owned leaderboard saved separately inside each world folder. */
public final class LeaderboardStorage {
    private static final int MAX_ACCEPTED_SCORE = 1_000_000;
    private static final int MAX_STORED_PLAYERS = 1_000;
    private static final int TOP_SIZE = 10;
    private static final Map<MinecraftServer, Map<UUID, ScoreEntry>> RECORDS = new WeakHashMap<>();

    private LeaderboardStorage() {
    }

    public static void initialize() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Map<UUID, ScoreEntry> records = RECORDS.remove(server);
            if (records != null) {
                save(server, records);
            }
        });
    }

    public static void submit(ServerPlayer player, int claimedScore) {
        if (claimedScore <= 0 || claimedScore > MAX_ACCEPTED_SCORE) {
            return;
        }

        MinecraftServer server = player.serverLevel().getServer();
        if (server == null) {
            return;
        }

        Map<UUID, ScoreEntry> records = RECORDS.computeIfAbsent(server, LeaderboardStorage::load);
        UUID id = player.getUUID();
        String name = player.getName().getString();
        ScoreEntry previous = records.get(id);
        int best = previous == null ? claimedScore : Math.max(previous.score(), claimedScore);
        records.put(id, new ScoreEntry(id, name, best));
        trim(records);
        save(server, records);
    }

    public static void sendTop(ServerPlayer player) {
        MinecraftServer server = player.serverLevel().getServer();
        if (server == null) {
            return;
        }

        Map<UUID, ScoreEntry> records = RECORDS.computeIfAbsent(server, LeaderboardStorage::load);
        String serialized = records.values().stream()
            .sorted(Comparator.comparingInt(ScoreEntry::score).reversed()
                .thenComparing(ScoreEntry::name, String.CASE_INSENSITIVE_ORDER))
            .limit(TOP_SIZE)
            .map(entry -> entry.name() + "\t" + entry.score())
            .reduce((first, second) -> first + "\n" + second)
            .orElse("");

        ServerPlayNetworking.send(player,
            new LeaderboardPayloads.TopResponse(serialized));
    }

    private static Map<UUID, ScoreEntry> load(MinecraftServer server) {
        Map<UUID, ScoreEntry> records = new HashMap<>();
        Path file = scoreFile(server);
        if (!Files.isRegularFile(file)) {
            return records;
        }

        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] parts = line.split("\\t", 3);
                if (parts.length != 3) {
                    continue;
                }
                try {
                    UUID id = UUID.fromString(parts[0]);
                    String name = parts[1];
                    int score = Integer.parseInt(parts[2]);
                    if (!name.isBlank() && score > 0 && score <= MAX_ACCEPTED_SCORE) {
                        records.put(id, new ScoreEntry(id, name, score));
                    }
                } catch (IllegalArgumentException ignored) {
                    // Ignore a malformed entry without losing the other records.
                }
            }
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not load server TOP: " + exception.getMessage());
        }
        trim(records);
        return records;
    }

    private static void save(MinecraftServer server, Map<UUID, ScoreEntry> records) {
        Path file = scoreFile(server);
        try {
            Files.createDirectories(file.getParent());
            List<String> lines = records.values().stream()
                .sorted(Comparator.comparing(ScoreEntry::id))
                .map(entry -> entry.id() + "\t" + entry.name() + "\t" + entry.score())
                .toList();
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not save server TOP: " + exception.getMessage());
        }
    }

    private static Path scoreFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT)
            .resolve("data")
            .resolve("neon_serpent_top.tsv");
    }

    private static void trim(Map<UUID, ScoreEntry> records) {
        if (records.size() <= MAX_STORED_PLAYERS) {
            return;
        }
        List<ScoreEntry> ranked = new ArrayList<>(records.values());
        ranked.sort(Comparator.comparingInt(ScoreEntry::score).reversed());
        records.clear();
        ranked.stream().limit(MAX_STORED_PLAYERS)
            .forEach(entry -> records.put(entry.id(), entry));
    }

    private record ScoreEntry(UUID id, String name, int score) {
    }
}
