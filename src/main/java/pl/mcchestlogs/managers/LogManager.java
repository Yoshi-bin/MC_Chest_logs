package pl.mcchestlogs.managers;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import pl.mcchestlogs.MCChestLogs;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class LogManager {

    private final MCChestLogs plugin;
    private final Path logsDir;
    private DateTimeFormatter dateFormatter;
    private DateTimeFormatter datetimeFormatter;

    public LogManager(MCChestLogs plugin) {
        this.plugin = plugin;
        this.logsDir = plugin.getDataFolder().toPath().resolve("logs");
        reloadFormatters();

        try {
            Files.createDirectories(logsDir);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to create logs directory: " + e.getMessage());
        }
    }

    /** Reloads date/time formatters from config. */
    public void reloadFormatters() {
        String datePattern = plugin.getConfig().getString("date-format", "yyyy-MM-dd");
        String datetimePattern = plugin.getConfig().getString("datetime-format", "yyyy-MM-dd HH:mm:ss");
        this.dateFormatter = DateTimeFormatter.ofPattern(datePattern);
        this.datetimeFormatter = DateTimeFormatter.ofPattern(datetimePattern);
    }

    public void logOpen(Player player, InventoryType type, Location loc) {
        String entry = buildEntry("OPEN", player.getName(), type, loc, null);
        writeLog(entry, player.getName());
    }

    public void logClose(Player player, InventoryType type, Location loc) {
        String entry = buildEntry("CLOSE", player.getName(), type, loc, null);
        writeLog(entry, player.getName());
    }

    public void logItemAction(Player player, String action, ItemStack item, InventoryType type, Location loc) {
        String itemInfo = item.getType().name() + " x" + item.getAmount();
        String entry = buildEntry(action, player.getName(), type, loc, itemInfo);
        writeLog(entry, player.getName());
    }

    private String buildEntry(String action, String playerName, InventoryType type, Location loc, String itemInfo) {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(LocalDateTime.now().format(datetimeFormatter)).append("]");
        sb.append(" ").append(padRight(action, 20));
        sb.append(" | Player: ").append(padRight(playerName, 16));
        sb.append(" | Type: ").append(padRight(formatType(type), 12));
        sb.append(" | World: ").append(padRight(getWorldName(loc), 12));
        sb.append(" | X: ").append(padLeft(String.valueOf(loc.getBlockX()), 6));
        sb.append(" Y: ").append(padLeft(String.valueOf(loc.getBlockY()), 4));
        sb.append(" Z: ").append(padLeft(String.valueOf(loc.getBlockZ()), 6));
        if (itemInfo != null) {
            sb.append(" | Item: ").append(itemInfo);
        }
        return sb.toString();
    }

    private void writeLog(String entry, String playerName) {
        String dateStr = LocalDate.now().format(dateFormatter);

        // Globalny log dzienny: logs/2025-03-19.log
        Path globalLog = logsDir.resolve(dateStr + ".log");

        // Log per gracz: logs/players/Steve/2025-03-19.log
        Path playerDir = logsDir.resolve("players").resolve(playerName);

        try {
            Files.createDirectories(playerDir);
            Path playerLog = playerDir.resolve(dateStr + ".log");
            appendToFile(globalLog, entry);
            appendToFile(playerLog, entry);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to write log: " + e.getMessage());
        }
    }

    private void appendToFile(Path path, String entry) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(entry);
            writer.newLine();
        }
    }

    private String formatType(InventoryType type) {
        return switch (type) {
            case CHEST -> "Chest";
            case BARREL -> "Barrel";
            case SHULKER_BOX -> "ShulkerBox";
            case ENDER_CHEST -> "EnderChest";
            default -> type.name();
        };
    }

    private String getWorldName(Location loc) {
        return loc.getWorld() != null ? loc.getWorld().getName() : "unknown";
    }

    private String padRight(String s, int length) {
        if (s.length() >= length) return s;
        return s + " ".repeat(length - s.length());
    }

    private String padLeft(String s, int length) {
        if (s.length() >= length) return s;
        return " ".repeat(length - s.length()) + s;
    }

    /** Reads logs for a given location from the last daysBack days. */
    public List<String> getLogsForLocation(Location loc, int daysBack) {
        List<String> result = new ArrayList<>();

        String worldName = getWorldName(loc);
        String xPattern = "X: " + String.format("%6d", loc.getBlockX());
        String yPattern = "Y: " + String.format("%4d", loc.getBlockY());
        String zPattern = "Z: " + String.format("%6d", loc.getBlockZ());
        String worldPattern = "World: " + padRight(worldName, 12);

        for (int i = 0; i <= daysBack; i++) {
            LocalDate date = LocalDate.now().minusDays(i);
            Path logFile = logsDir.resolve(date.format(dateFormatter) + ".log");

            if (!Files.exists(logFile)) continue;

            try {
                List<String> lines = Files.readAllLines(logFile);
                for (String line : lines) {
                    if (line.contains(xPattern)
                            && line.contains(yPattern)
                            && line.contains(zPattern)
                            && line.contains(worldPattern)) {
                        result.add(line);
                    }
                }
            } catch (IOException e) {
                plugin.getLogger().warning("Failed to read log " + logFile + ": " + e.getMessage());
            }
        }

        return result;
    }

    public Path getLogsDir() {
        return logsDir;
    }

    /** Deletes log files older than log-retention-days. Scans global logs/ and logs/players/**. */
    public void purgeOldLogs() {
        int retentionDays = plugin.getConfig().getInt("log-retention-days", 7);
        if (retentionDays <= 0) return;

        LocalDate cutoff = LocalDate.now().minusDays(retentionDays);
        int[] deleted = {0};

        try (Stream<Path> all = Files.walk(logsDir)) {
            all.filter(Files::isRegularFile)
               .filter(p -> p.toString().endsWith(".log"))
               .filter(p -> {
                   String name = p.getFileName().toString().replace(".log", "");
                   try {
                       LocalDate fileDate = LocalDate.parse(name, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                       return fileDate.isBefore(cutoff);
                   } catch (Exception e) {
                       return false;
                   }
               })
               .forEach(p -> {
                   try {
                       Files.delete(p);
                       deleted[0]++;
                   } catch (IOException e) {
                       plugin.getLogger().warning("Failed to delete old log " + p + ": " + e.getMessage());
                   }
               });
        } catch (IOException e) {
            plugin.getLogger().warning("Log cleanup failed: " + e.getMessage());
        }

        if (deleted[0] > 0) {
            plugin.getLogger().info("Log cleanup: deleted " + deleted[0] + " file(s) older than " + retentionDays + " days.");
        }
    }
}
