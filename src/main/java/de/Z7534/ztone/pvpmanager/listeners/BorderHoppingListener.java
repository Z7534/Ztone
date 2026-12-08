package de.Z7534.ztone.pvpmanager.listeners;

import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import de.Z7534.ztone.pvpmanager.Pvpmanager;
import de.Z7534.ztone.pvpmanager.managers.BorderHoppingManager;
import io.papermc.paper.event.entity.EntityMoveEvent;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.ArrayList;
import java.util.List;

public class BorderHoppingListener implements Listener {

    private final Pvpmanager plugin;

    public BorderHoppingListener(Pvpmanager plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) return;

        BorderHoppingManager mgr = plugin.getBorderHoppingManager();
        if (mgr == null) return;

        if (!plugin.getCombatManager().isTagged(event.getPlayer().getUniqueId())) {
            return;
        }

        mgr.handleMove(event, true, mgr.isEnabled());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onToggleGlide(EntityToggleGlideEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!event.isGliding()) return;

        BorderHoppingManager mgr = plugin.getBorderHoppingManager();
        if (mgr == null) return;

        if (mgr.isGlideLocked(player.getUniqueId())) {
            event.setCancelled(true);
            player.setGliding(false);
            mgr.removeAttachedFireworks(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onElytraBoost(PlayerElytraBoostEvent event) {
        Player player = event.getPlayer();
        BorderHoppingManager mgr = plugin.getBorderHoppingManager();
        if (mgr == null) return;

        if (mgr.isGlideLocked(player.getUniqueId())) {
            event.setCancelled(true);
            event.setShouldConsume(false);
            if (player.isGliding()) {
                player.setGliding(false);
            }
            mgr.removeAttachedFireworks(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        BorderHoppingManager mgr = plugin.getBorderHoppingManager();
        if (mgr == null || !mgr.isEnabled() || !mgr.isBlockEnderPearl()) return;

        Player player = event.getPlayer();
        if (!plugin.getCombatManager().isTagged(player.getUniqueId())) return;

        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        String causeName = cause.name();
        boolean isMobilityTeleport = cause == PlayerTeleportEvent.TeleportCause.ENDER_PEARL
                || "CHORUS_FRUIT".equals(causeName)
                || "CONSUMABLE_EFFECT".equals(causeName);
        if (!isMobilityTeleport) return;

        Location to = event.getTo();
        if (to == null) return;

        if (mgr.isWorldGuardDeniedForPlayer(player, to)
                && !mgr.isWorldGuardDeniedForPlayer(player, event.getFrom())) {
            event.setCancelled(true);
            mgr.sendWarning(player, false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityMove(EntityMoveEvent event) {
        LivingEntity mount = event.getEntity();
        List<Entity> currentPassengers = mount.getPassengers();
        if (currentPassengers.isEmpty()) return;
        if (!event.hasChangedBlock()) return;

        BorderHoppingManager mgr = plugin.getBorderHoppingManager();
        if (mgr == null) return;

        Location to = event.getTo();
        Location from = event.getFrom();
        boolean checkWg = mgr.isEnabled();

        List<Player> blockedRiders = null;
        for (Entity passenger : currentPassengers) {
            if (passenger instanceof Player p && plugin.getCombatManager().isTagged(p.getUniqueId())) {
                if (mgr.isRestrictedZone(p, to, true, checkWg)) {
                    if (blockedRiders == null) {
                        blockedRiders = new ArrayList<>();
                    }
                    blockedRiders.add(p);
                }
            }
        }

        if (blockedRiders == null) return;

        List<Entity> allPassengers = new ArrayList<>(currentPassengers);
        mount.eject();
        event.setCancelled(true);

        for (Entity passenger : allPassengers) {
            if (passenger instanceof Player p) {
                mgr.safeTeleport(p, from);
            } else {
                passenger.teleport(from);
            }
        }

        for (Player blocked : blockedRiders) {
            mgr.launchPlayerAwayFromClaim(blocked, from, to);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        BorderHoppingManager mgr = plugin.getBorderHoppingManager();
        if (mgr != null) {
            mgr.cleanup(event.getPlayer().getUniqueId());
        }
    }
}
