package de.Z7534.ztone.clansystem.listeners;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.Clan;
import de.Z7534.ztone.clansystem.models.ClanWar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;

import java.time.Duration;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class PlayerListener implements Listener {

    private final Ztone plugin;

    public PlayerListener(Ztone plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        plugin.getDatabaseManager().clearExpiredCooldowns();
        if (plugin.getClanInactivityManager() != null) {
            plugin.getClanInactivityManager().touchMemberActivity(player);
        }
        notifyIfInActiveWar(player);

        if (plugin.getGlowManager() != null) {
            plugin.getGlowManager().onJoin(player);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    plugin.getGlowManager().applyToPlayer(player);
                }
            }, 2L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        if (plugin.getClanInactivityManager() != null) {
            plugin.getClanInactivityManager().touchMemberActivity(player);
        }

        if (plugin.getGlowManager() != null) {
            plugin.getGlowManager().onQuit(player);
        }

        ChatListener.clearToggles(player.getUniqueId());
        plugin.getChatInputManager().cancel(player.getUniqueId());

        de.Z7534.ztone.clansystem.gui.AbstractGUI.removeOpenGui(player);
        de.Z7534.ztone.clansystem.gui.ClanChestGUI.removeOpenChest(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();

        if (plugin.getGlowManager() != null) {
            plugin.getGlowManager().onJoin(player);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    plugin.getGlowManager().applyToPlayer(player);
                }
            }, 2L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();

        if (plugin.getGlowManager() != null) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    plugin.getGlowManager().applyToPlayer(player);
                }
            }, 2L);
        }
    }
    private void notifyIfInActiveWar(Player player) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            if (plugin.getClanManager() == null || plugin.getWarManager() == null) return;

            Clan clan = plugin.getClanManager().getClanByPlayer(player);
            if (clan == null) return;

            List<ClanWar> activeWars = plugin.getWarManager().getActiveWarsForClan(clan.getId());
            if (activeWars.isEmpty()) return;

            for (ClanWar war : activeWars) {
                int ourMainId = war.getMainClanIdForSide(clan.getId());
                if (ourMainId == -1) ourMainId = clan.getId();
                int enemyClanId = war.getOpponent(ourMainId);
                Clan enemyClan = plugin.getClanManager().getClan(enemyClanId);
                String enemyName = enemyClan != null ? enemyClan.getColoredName() : ("Clan #" + enemyClanId);
                boolean isAlly = war.isAllyInWar(clan.getId());
                String prefix = plugin.getMessageManager().getPrefix();

                boolean isFighter = war.isParticipant(player.getUniqueId());
                boolean eliminated = war.isEliminated(player.getUniqueId());

                player.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&8&m--------------------------------------------------"));
                player.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps(
                        "&c&lAchtung: &eDein Clan befindet sich aktuell " + (isAlly ? "als Kriegs-Allianz " : "") + "im Clankrieg gegen " + enemyName + "&e!")));
                if (isFighter && !eliminated) {
                    player.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps(
                            "&c&lDu nimmst als Kämpfer teil! &7(1 Leben)")));
                    player.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps(
                            "&ePvP gegen gegnerische Kämpfer ist außerhalb von Claims aktiv!")));
                } else if (eliminated) {
                    player.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps(
                            "&7Du bist in diesem Clankrieg bereits &4ausgeschieden&7.")));
                } else {
                    player.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps(
                            "&7Du nimmst an diesem Clankrieg als Zuschauer teil.")));
                }
                player.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&8&m--------------------------------------------------"));

                Title title = Title.title(
                        de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("&c&lClankrieg aktiv!")),
                        de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps(
                                (isFighter && !eliminated) ? "&eDu bist als &cKämpfer &eim Krieg!"
                                        : eliminated ? "&7Du bist bereits ausgeschieden."
                                        : "&7Dein Clan ist im Krieg!")),
                        Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3500), Duration.ofMillis(1000))
                );
                player.showTitle(title);
                player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.8f, 1.0f);
            }
        }, 20L);
    }
}
