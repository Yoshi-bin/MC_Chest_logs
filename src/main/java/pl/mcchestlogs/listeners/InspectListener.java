package pl.mcchestlogs.listeners;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import pl.mcchestlogs.MCChestLogs;

import java.util.List;
import java.util.Set;

public class InspectListener implements Listener {

    private final MCChestLogs plugin;

    // All supported container block types
    private static final Set<Material> CONTAINER_TYPES = Set.of(
            Material.CHEST,
            Material.TRAPPED_CHEST,
            Material.BARREL,
            Material.SHULKER_BOX,
            Material.WHITE_SHULKER_BOX, Material.ORANGE_SHULKER_BOX, Material.MAGENTA_SHULKER_BOX,
            Material.LIGHT_BLUE_SHULKER_BOX, Material.YELLOW_SHULKER_BOX, Material.LIME_SHULKER_BOX,
            Material.PINK_SHULKER_BOX, Material.GRAY_SHULKER_BOX, Material.LIGHT_GRAY_SHULKER_BOX,
            Material.CYAN_SHULKER_BOX, Material.PURPLE_SHULKER_BOX, Material.BLUE_SHULKER_BOX,
            Material.BROWN_SHULKER_BOX, Material.GREEN_SHULKER_BOX, Material.RED_SHULKER_BOX,
            Material.BLACK_SHULKER_BOX,
            Material.ENDER_CHEST
    );

    public InspectListener(MCChestLogs plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();

        Material toolMaterial = getInspectTool();
        if (player.getInventory().getItemInMainHand().getType() != toolMaterial) return;

        String permission = plugin.getConfig().getString("inspect-permission", "MCChestLogs.inspect");
        if (!permission.isEmpty() && !plugin.isTrusted(player, permission)) return;

        Block block = event.getClickedBlock();
        if (block == null) return;
        if (!CONTAINER_TYPES.contains(block.getType())) return;

        event.setCancelled(true);

        Location loc = block.getLocation();
        String containerName = formatContainerName(block.getType());

        int daysBack = plugin.getConfig().getInt("inspect-days-back", 7);
        List<String> logs = plugin.getLogManager().getLogsForLocation(loc, daysBack);
        displayLogs(player, logs, loc, containerName);
    }

    private void displayLogs(Player player, List<String> logs, Location loc, String containerName) {
        int pageSize = plugin.getConfig().getInt("inspect-page-size", 10);

        player.sendMessage("§8§m                                        ");
        player.sendMessage("§6§lMCChestLogs §8» §e" + containerName);
        player.sendMessage("§8§m                                        ");

        // Skip opens/closes, show item actions only
        List<String> itemLogs = logs.stream()
                .filter(l -> !l.contains("OPEN") && !l.contains("CLOSE"))
                .toList();

        if (itemLogs.isEmpty()) {
            player.sendMessage("§7  No logs found for this location.");
        } else {
            int total = itemLogs.size();
            List<String> toShow = itemLogs.subList(Math.max(0, total - pageSize), total);

            for (String line : toShow) {
                player.sendMessage(formatLogLine(line));
            }

            if (total > pageSize) {
                player.sendMessage("§7  ... and §e" + (total - pageSize) + "§7 earlier entries.");
            }
            player.sendMessage("§7  Total: §e" + total + " §7entries");
        }

        player.sendMessage("§8§m                                        ");
    }

    private String formatLogLine(String raw) {
        String datetime = extractBetween(raw, "[", "]");
        String player   = extractAfter(raw, "Player: ", "|").trim();
        String item     = raw.contains("Item: ") ? extractAfter(raw, "Item: ", null).trim() : null;

        String actionColor;
        String actionLabel;
        if      (raw.contains("OPEN"))    { actionColor = "§a"; actionLabel = "opened";  }
        else if (raw.contains("CLOSE"))   { actionColor = "§c"; actionLabel = "closed";  }
        else if (raw.contains("took"))    { actionColor = "§e"; actionLabel = "took";    }
        else if (raw.contains("put"))     { actionColor = "§b"; actionLabel = "put";     }
        else if (raw.contains("dropped")) { actionColor = "§4"; actionLabel = "dropped"; }
        else                              { actionColor = "§7"; actionLabel = "?";        }

        StringBuilder sb = new StringBuilder();
        sb.append("§8[").append(datetime).append("§8] ");
        sb.append(actionColor).append("§l").append(actionLabel).append("§r §7» ");
        sb.append("§f").append(player);
        if (item != null && !item.isEmpty()) {
            sb.append(" §8| §e").append(item);
        }
        return sb.toString();
    }

    /** Returns text between 'start' and 'end' markers. */
    private String extractBetween(String s, String start, String end) {
        int from = s.indexOf(start);
        if (from < 0) return "";
        from += start.length();
        if (end == null) return s.substring(from);
        int to = s.indexOf(end, from);
        return to < 0 ? s.substring(from) : s.substring(from, to);
    }

    /** Returns text after 'start' up to 'end'. */
    private String extractAfter(String s, String start, String end) {
        int from = s.indexOf(start);
        if (from < 0) return "";
        from += start.length();
        if (end == null) return s.substring(from);
        int to = s.indexOf(end, from);
        return to < 0 ? s.substring(from) : s.substring(from, to);
    }

    private String formatContainerName(Material material) {
        return switch (material) {
            case CHEST -> "Chest";
            case TRAPPED_CHEST -> "Trapped Chest";
            case BARREL -> "Barrel";
            case ENDER_CHEST -> "Ender Chest";
            default -> material.name().contains("SHULKER") ? "Shulker Box" : material.name();
        };
    }

    private Material getInspectTool() {
        String name = plugin.getConfig().getString("inspect-tool", "GOLDEN_HOE");
        try {
            return Material.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid inspect-tool in config: " + name + ". Using GOLDEN_HOE.");
            return Material.GOLDEN_HOE;
        }
    }
}
