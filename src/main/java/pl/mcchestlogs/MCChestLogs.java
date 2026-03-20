package pl.mcchestlogs;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mcchestlogs.commands.ChestLogsCommand;
import pl.mcchestlogs.listeners.ChestListener;
import pl.mcchestlogs.listeners.InspectListener;
import pl.mcchestlogs.managers.LogManager;

public class MCChestLogs extends JavaPlugin {

    private LogManager logManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.logManager = new LogManager(this);

        getServer().getPluginManager().registerEvents(new ChestListener(this), this);
        getServer().getPluginManager().registerEvents(new InspectListener(this), this);

        var cmd = getCommand("chestlogs");
        if (cmd != null) {
            var executor = new ChestLogsCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        // Run cleanup now, then every 24 hours
        long ticksPerDay = 20L * 60 * 60 * 24;
        getServer().getScheduler().runTaskTimerAsynchronously(this, () -> logManager.purgeOldLogs(), 0L, ticksPerDay);

        getLogger().info("MCChestLogs loaded! Logs saved in: " + logManager.getLogsDir());
    }

    @Override
    public void onDisable() {
        getLogger().info("MCChestLogs disabled.");
    }

    public LogManager getLogManager() {
        return logManager;
    }

    /** Returns true if sender has permission OR is on the trusted-players list. */
    public boolean isTrusted(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) return true;
        if (!(sender instanceof Player player)) return false;
        return getConfig().getStringList("trusted-players").stream()
                .anyMatch(name -> name.equalsIgnoreCase(player.getName()));
    }
}
