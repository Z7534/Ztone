package de.Z7534.ztone.pvpmanager.listeners;

import de.Z7534.ztone.pvpmanager.Pvpmanager;
import de.Z7534.ztone.pvpmanager.permissions.Permissions;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ActionBlockListener implements Listener {

    private static final Set<InventoryType> CONTAINER_TYPES = Set.of(
            InventoryType.CHEST,
            InventoryType.DISPENSER,
            InventoryType.DROPPER,
            InventoryType.FURNACE,
            InventoryType.BREWING,
            InventoryType.HOPPER,
            InventoryType.SHULKER_BOX,
            InventoryType.BARREL,
            InventoryType.BLAST_FURNACE,
            InventoryType.SMOKER,
            InventoryType.ENDER_CHEST,
            InventoryType.CRAFTER
    );

    private final Pvpmanager plugin;

    public ActionBlockListener(Pvpmanager plugin) {
        this.plugin = plugin;
    }

    private boolean isTagged(Player player) {
        return plugin.getCombatManager().isTagged(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getConfigManager().config().getBoolean("Disable On Hit.Fly", true)) {
            return;
        }
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        if (isTagged(player) && !player.hasPermission(Permissions.EXEMPT_DISABLEACTIONS) && !player.hasPermission(Permissions.EXEMPT)) {
            event.setCancelled(true);
            player.setFlying(false);
            player.setAllowFlight(false);
            plugin.getMessageDispatcher().send(player, "Flight_Disabled_InCombat");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (!plugin.getConfigManager().config().getBoolean("Combat Tag.Actions Blocked.Teleport", true)) {
            return;
        }
        Player player = event.getPlayer();
        // Allow ZProtect anti-cheat setbacks during PvP combat
        if (player.hasMetadata("zprotect_setback")) {
            return;
        }
        if (!isTagged(player) || plugin.getCombatManager().hasTeleportBypass(player.getUniqueId())
                || player.hasPermission(Permissions.EXEMPT_DISABLEACTIONS) || player.hasPermission(Permissions.EXEMPT)) {
            return;
        }

        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        if (cause == PlayerTeleportEvent.TeleportCause.COMMAND || cause == PlayerTeleportEvent.TeleportCause.PLUGIN) {
            event.setCancelled(true);
            plugin.getMessageDispatcher().send(player, "Teleport_Blocked_InCombat");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractContainer(PlayerInteractEvent event) {
        if (!plugin.getConfigManager().config().getBoolean("Combat Tag.Actions Blocked.Open Inventory", false)) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        Player player = event.getPlayer();
        if (!isTagged(player) || player.hasPermission(Permissions.EXEMPT_DISABLEACTIONS) || player.hasPermission(Permissions.EXEMPT)) {
            return;
        }

        Material mat = event.getClickedBlock().getType();
        if (mat == Material.ENDER_CHEST || event.getClickedBlock().getState(false) instanceof Container) {
            event.setCancelled(true);
            plugin.getMessageDispatcher().send(player, "Container_Blocked_InCombat");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!plugin.getConfigManager().config().getBoolean("Combat Tag.Actions Blocked.Open Inventory", false)) {
            return;
        }
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (!isTagged(player) || player.hasPermission(Permissions.EXEMPT_DISABLEACTIONS) || player.hasPermission(Permissions.EXEMPT)) {
            return;
        }

        InventoryType type = event.getInventory().getType();
        boolean isContainer = CONTAINER_TYPES.contains(type)
                || (event.getInventory().getHolder(false) instanceof Container);

        if (isContainer) {
            event.setCancelled(true);
            plugin.getMessageDispatcher().send(player, "Container_Blocked_InCombat");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        Material type = event.getItem().getType();

        if (type == Material.ENCHANTED_GOLDEN_APPLE) {
            if (plugin.getCooldownManager().isEgappleOnCooldown(player)) {
                event.setCancelled(true);
                long remaining = plugin.getCooldownManager().getEgappleRemaining(player);
                plugin.getMessageDispatcher().send(player, "Egapple_Cooldown",
                        Map.of("time", String.valueOf(remaining)));
                return;
            }
            plugin.getCooldownManager().triggerEgapple(player);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!plugin.getConfigManager().config().getBoolean("Combat Tag.Actions Blocked.Commands.Enabled", true)) {
            return;
        }
        Player player = event.getPlayer();
        if (!isTagged(player)) {
            return;
        }
        if (player.hasPermission(Permissions.EXEMPT_BLOCKCOMMANDS) || player.hasPermission(Permissions.EXEMPT)) {
            return;
        }

        String msg = event.getMessage();
        if (msg.startsWith("/")) {
            msg = msg.substring(1);
        }
        String baseCmd = msg.split(" ", 2)[0].toLowerCase(Locale.ROOT);
        int colonIdx = baseCmd.indexOf(':');
        if (colonIdx >= 0 && colonIdx + 1 < baseCmd.length()) {
            baseCmd = baseCmd.substring(colonIdx + 1);
        }

        boolean whitelist = plugin.getConfigManager().config().getBoolean("Combat Tag.Actions Blocked.Commands.Whitelist", true);
        List<String> list = plugin.getConfigManager().config().getStringList("Combat Tag.Actions Blocked.Commands.Command List");
        boolean inList = false;
        for (String entry : list) {
            if (entry != null && entry.trim().equalsIgnoreCase(baseCmd)) {
                inList = true;
                break;
            }
        }

        boolean blocked = whitelist ? !inList : inList;
        if (blocked) {
            event.setCancelled(true);
            plugin.getMessageDispatcher().send(player, "Command_Denied_InCombat");
        }
    }
}
