package pl.mcchestlogs.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import pl.mcchestlogs.MCChestLogs;

import java.util.List;

public class ChestLogsCommand implements CommandExecutor, TabCompleter {

    private final MCChestLogs plugin;

    public ChestLogsCommand(MCChestLogs plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.isTrusted(sender, "MCChestLogs.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command!");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.reloadConfig();
                plugin.getLogManager().reloadFormatters();
                sender.sendMessage("§a[MCChestLogs] §fConfiguration reloaded.");
            }
            case "help" -> sendHelp(sender);
            case "info" -> {
                sender.sendMessage("§6[MCChestLogs] §fVersion: §e" + plugin.getDescription().getVersion());
                sender.sendMessage("§6[MCChestLogs] §fLog directory: §e" + plugin.getLogManager().getLogsDir().toAbsolutePath());
                sender.sendMessage("§6[MCChestLogs] §fLog opens: §e" + plugin.getConfig().getBoolean("log-open"));
                sender.sendMessage("§6[MCChestLogs] §fLog closes: §e" + plugin.getConfig().getBoolean("log-close"));
                sender.sendMessage("§6[MCChestLogs] §fLog items: §e" + plugin.getConfig().getBoolean("log-items"));
            }
            default -> sender.sendMessage("§c[MCChestLogs] Unknown command. Use /chestlogs help");
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6§l=== MCChestLogs - Help ===");
        sender.sendMessage("§e/chestlogs reload §7- Reload configuration");
        sender.sendMessage("§e/chestlogs info   §7- Show plugin info");
        sender.sendMessage("§e/chestlogs help   §7- Show this message");
        sender.sendMessage("§7Logs are saved in: §fplugins/MCChestLogs/logs/");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.isTrusted(sender, "MCChestLogs.admin")) return List.of();
        if (args.length == 1) {
            return List.of("reload", "info", "help").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
