package pl.mcchestlogs.listeners;

import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import pl.mcchestlogs.MCChestLogs;

import java.util.EnumSet;
import java.util.Set;

import org.bukkit.Location;

public class ChestListener implements Listener {

    private final MCChestLogs plugin;

    private static final Set<InventoryType> ALL_CHEST_TYPES = EnumSet.of(
            InventoryType.CHEST,
            InventoryType.BARREL,
            InventoryType.SHULKER_BOX,
            InventoryType.ENDER_CHEST
    );

    public ChestListener(MCChestLogs plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!plugin.getConfig().getBoolean("log-open", true)) return;

        Inventory inv = event.getInventory();
        if (!isTrackedType(inv.getType())) return;

        Location loc = getLocation(inv);
        if (loc == null) return;

        plugin.getLogManager().logOpen(player, inv.getType(), loc);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!plugin.getConfig().getBoolean("log-close", true)) return;

        Inventory inv = event.getInventory();
        if (!isTrackedType(inv.getType())) return;

        Location loc = getLocation(inv);
        if (loc == null) return;

        plugin.getLogManager().logClose(player, inv.getType(), loc);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!plugin.getConfig().getBoolean("log-items", true)) return;

        // Top inventory (not player's inventory)
        Inventory topInv = event.getView().getTopInventory();
        if (!isTrackedType(topInv.getType())) return;

        Location loc = getLocation(topInv);
        if (loc == null) return;

        InventoryAction action = event.getAction();

        if (event.getClickedInventory() != null && event.getClickedInventory().equals(topInv)) {
            switch (action) {
                case PICKUP_ALL, PICKUP_HALF, PICKUP_ONE, PICKUP_SOME -> {
                    ItemStack item = event.getCurrentItem();
                    if (isRealItem(item)) {
                        plugin.getLogManager().logItemAction(player, "zabrał", item, topInv.getType(), loc);
                    }
                }
                case PLACE_ALL, PLACE_ONE, PLACE_SOME -> {
                    ItemStack item = event.getCursor();
                    if (isRealItem(item)) {
                        plugin.getLogManager().logItemAction(player, "włożył", item, topInv.getType(), loc);
                    }
                }
                case SWAP_WITH_CURSOR -> {
                    ItemStack placed = event.getCursor();
                    ItemStack taken = event.getCurrentItem();
                    if (isRealItem(placed)) {
                        plugin.getLogManager().logItemAction(player, "włożył", placed, topInv.getType(), loc);
                    }
                    if (isRealItem(taken)) {
                        plugin.getLogManager().logItemAction(player, "zabrał", taken, topInv.getType(), loc);
                    }
                }
                case DROP_ALL_SLOT, DROP_ONE_SLOT -> {
                    ItemStack item = event.getCurrentItem();
                    if (isRealItem(item)) {
                        plugin.getLogManager().logItemAction(player, "WYRZUCENIE", item, topInv.getType(), loc);
                    }
                }
                case MOVE_TO_OTHER_INVENTORY -> {
                    ItemStack item = event.getCurrentItem();
                    if (isRealItem(item)) {
                        plugin.getLogManager().logItemAction(player, "took (shift)", item, topInv.getType(), loc);
                    }
                }
                default -> {}
            }
        } else {
            if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
                ItemStack item = event.getCurrentItem();
                if (isRealItem(item)) {
                    plugin.getLogManager().logItemAction(player, "put (shift)", item, topInv.getType(), loc);
                }
            }
        }
    }

    // Returns true if the type is enabled in config
    private boolean isTrackedType(InventoryType type) {
        if (!ALL_CHEST_TYPES.contains(type)) return false;
        return switch (type) {
            case CHEST -> plugin.getConfig().getBoolean("log-types.chest", true);
            case BARREL -> plugin.getConfig().getBoolean("log-types.barrel", true);
            case SHULKER_BOX -> plugin.getConfig().getBoolean("log-types.shulker-box", true);
            case ENDER_CHEST -> plugin.getConfig().getBoolean("log-types.ender-chest", false);
            default -> false;
        };
    }

    private Location getLocation(Inventory inv) {
        InventoryHolder holder = inv.getHolder();
        if (holder instanceof BlockState blockState) {
            return blockState.getLocation();
        }
        return inv.getLocation();
    }

    private boolean isRealItem(ItemStack item) {
        return item != null && !item.getType().isAir() && item.getAmount() > 0;
    }
}
