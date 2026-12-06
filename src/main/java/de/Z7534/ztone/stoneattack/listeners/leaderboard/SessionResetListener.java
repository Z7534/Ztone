package de.Z7534.ztone.stoneattack.listeners.leaderboard;

import de.Z7534.ztone.stoneattack.Stoneattack;
import de.Z7534.ztone.stoneattack.modules.leaderboard.LeaderboardModule;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class SessionResetListener implements Listener {

    private final Stoneattack plugin;

    public SessionResetListener(Stoneattack plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        LeaderboardModule module = plugin.getLeaderboardModule();
        if (module == null) {
            return;
        }
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin.getPlugin(), () -> {
            LeaderboardModule current = plugin.getLeaderboardModule();
            if (current != null && player.isOnline()) {
                current.getCache().onPlayerJoin(player);
            }
        }, 1L);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        LeaderboardModule module = plugin.getLeaderboardModule();
        if (module != null) {
            module.getSessionManager().resetPlayer(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        LeaderboardModule module = plugin.getLeaderboardModule();
        if (module != null) {
            module.getCache().onPlayerQuit(event.getPlayer());
            module.getSessionManager().forget(event.getPlayer().getUniqueId());
            module.getHologramManager().despawnAllForPlayer(event.getPlayer());
        }
    }
}
