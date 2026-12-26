package com.neonserpent.net;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Persistent server-side reward allowance: three successful claims per UTC day. */
public final class DailyRewardLimitStore {
    public static final int DAILY_LIMIT = 3;

    private final Path file = FabricLoader.getInstance().getConfigDir()
        .resolve("neon-serpent-daily-rewards.txt");
    private final Map<UUID, Usage> usageByPlayer = new HashMap<>();

    public DailyRewardLimitStore() {
        load();
    }

    public synchronized int remaining(UUID playerId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Usage usage = usageByPlayer.get(playerId);
        int used = usage != null && usage.date().equals(today) ? usage.count() : 0;
        return Math.max(0, DAILY_LIMIT - used);
    }

    public synchronized boolean tryConsume(UUID playerId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Usage usage = usageByPlayer.get(playerId);
        int used = usage != null && usage.date().equals(today) ? usage.count() : 0;
        if (used >= DAILY_LIMIT) {
            return false;
        }
        usageByPlayer.put(playerId, new Usage(today, used + 1));
        save();
        return true;
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] parts = line.split("\\t");
                if (parts.length != 3) {
                    continue;
                }
                try {
                    UUID playerId = UUID.fromString(parts[0]);
                    LocalDate date = LocalDate.parse(parts[1]);
                    int count = Integer.parseInt(parts[2]);
                    if (count >= 0 && count <= DAILY_LIMIT) {
                        usageByPlayer.put(playerId, new Usage(date, count));
                    }
                } catch (RuntimeException ignored) {
                    // Ignore a malformed row but retain valid player records.
                }
            }
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not load daily reward limits: " + exception.getMessage());
        }
    }

    private void save() {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            var lines = usageByPlayer.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + "\\t" + entry.getValue().date()
                    + "\\t" + entry.getValue().count())
                .toList();
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not save daily reward limits: " + exception.getMessage());
        }
    }

    private record Usage(LocalDate date, int count) {
    }
}
