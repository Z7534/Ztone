package de.Z7534.ztone.dragonegg.manager;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.dragonegg.config.DragonEggConfig;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DragonEggManager {

    private final Ztone plugin;
    private final DragonEggConfig config;
    private final DragonEggBypassManager bypassManager;

    private final Set<UUID> eggHolders = ConcurrentHashMap.newKeySet();
    private BukkitTask scanTask;

    public DragonEggManager(Ztone plugin, DragonEggConfig config, DragonEggBypassManager bypassManager) {
        this.plugin = plugin;
        this.config = config;
        this.bypassManager = bypassManager;
    }

    public void start() {
        this.scanTask = Bukkit.getScheduler().runTaskTimer(plugin, this::scanAllOnlinePlayers, 20L, 20L);
    }

    public void stop() {
        if (scanTask != null) {
            scanTask.cancel();
            scanTask = null;
        }
        for (UUID uuid : eggHolders) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) {
                boolean clanGlow = plugin.getGlowManager() != null && plugin.getGlowManager().isClanGlowActive(p);
                if (!clanGlow && !isOtherExternalGlowActive(p)) {
                    p.setGlowing(false);
                }
            }
        }
        eggHolders.clear();
    }

    public void handleQuit(Player player) {
        if (player == null) return;
        UUID uuid = player.getUniqueId();
        eggHolders.remove(uuid);
        activeGlowingHolders.remove(uuid);
        boolean clanGlow = plugin.getGlowManager() != null && plugin.getGlowManager().isClanGlowActive(player);
        if (!clanGlow && !isOtherExternalGlowActive(player)) {
            player.setGlowing(false);
        }
    }

    public void scanAllOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            updatePlayer(player);
        }
    }

    public boolean checkHoldsEgg(Player player) {
        if (player == null || !player.isOnline()) return false;

        try {
            ItemStack cursor = player.getItemOnCursor();
            if (isOrContainsEgg(cursor)) {
                return true;
            }
        } catch (Throwable ignored) {}

        try {
            if (player.getOpenInventory() != null) {
                ItemStack cursor = player.getOpenInventory().getCursor();
                if (isOrContainsEgg(cursor)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}

        try {
            ItemStack[] contents = player.getInventory().getContents();
            if (contents != null) {
                for (ItemStack item : contents) {
                    if (isOrContainsEgg(item)) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {}

        return false;
    }

    public boolean isOrContainsEgg(ItemStack item) {
        if (item == null || item.isEmpty()) return false;

        Material type = item.getType();
        if (type == Material.DRAGON_EGG) {
            return config.isSecuredEgg(item);
        }

        // Nur bei echten Container-Typen ItemMeta anfordern (spart 95%+ teure getItemMeta()-Aufrufe)
        if (!isContainerMaterial(type)) {
            return false;
        }

        if (!item.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BlockStateMeta bsm && bsm.hasBlockState()) {
            BlockState state = bsm.getBlockState();
            if (state instanceof Container container) {
                for (ItemStack content : container.getInventory().getContents()) {
                    if (isOrContainsEgg(content)) {
                        return true;
                    }
                }
            }
        } else if (meta instanceof BundleMeta bundleMeta) {
            for (ItemStack content : bundleMeta.getItems()) {
                if (isOrContainsEgg(content)) {
                    return true;
                }
            }
        }

        return false;
    }

    public static boolean isContainerMaterial(Material type) {
        if (type == null || type.isAir()) return false;
        return isContainerMaterialName(type.name());
    }

    public static boolean isContainerMaterialName(String name) {
        if (name == null || name.isEmpty() || "AIR".equals(name)) return false;
        if (name.endsWith("SHULKER_BOX") || name.endsWith("BUNDLE")) return true;
        return switch (name) {
            case "CHEST", "TRAPPED_CHEST", "BARREL", "DISPENSER", "DROPPER", "HOPPER" -> true;
            default -> false;
        };
    }

    private final Set<UUID> activeGlowingHolders = ConcurrentHashMap.newKeySet();

    public void updatePlayer(Player player) {
        if (player == null || !player.isOnline()) return;

        boolean holdsEgg = checkHoldsEgg(player);
        UUID uuid = player.getUniqueId();
        boolean wasHolder = eggHolders.contains(uuid);
        boolean wasEggGlowing = activeGlowingHolders.contains(uuid);

        if (holdsEgg) {
            if (!wasHolder) {
                eggHolders.add(uuid);
                player.sendMessage(config.getMessage("egg-obtained"));
            }

            boolean bypassed = bypassManager.isActive(player);

            if (!bypassed) {
                activeGlowingHolders.add(uuid);
                if (!player.isGlowing()) {
                    player.setGlowing(true);
                } else if (!wasEggGlowing) {
                    // War bereits wegen Clan-Glow am Leuchten -> Metadata-Refresh, damit alle Spieler den DragonEgg-Glow sehen
                    player.setGlowing(false);
                    player.setGlowing(true);
                }
            } else {
                activeGlowingHolders.remove(uuid);
                boolean clanGlow = plugin.getGlowManager() != null && plugin.getGlowManager().isClanGlowActive(player);
                boolean otherExternal = isOtherExternalGlowActive(player);
                if (!clanGlow && !otherExternal) {
                    if (player.isGlowing()) {
                        player.setGlowing(false);
                    }
                } else if (wasEggGlowing && clanGlow && !otherExternal) {
                    player.setGlowing(false);
                    player.setGlowing(true);
                }
            }

        } else {
            activeGlowingHolders.remove(uuid);
            if (wasHolder) {
                eggHolders.remove(uuid);
                player.sendMessage(config.getMessage("egg-lost"));

                boolean clanGlow = plugin.getGlowManager() != null && plugin.getGlowManager().isClanGlowActive(player);
                boolean otherExternal = isOtherExternalGlowActive(player);
                if (!clanGlow && !otherExternal) {
                    player.setGlowing(false);
                } else if (clanGlow && !otherExternal) {
                    // Metadata-Refresh erzwingen, damit Nicht-Clan-Mitglieder den beendeten DragonEgg-Glow sofort verlieren
                    player.setGlowing(false);
                    player.setGlowing(true);
                }
            }
        }
    }

    private boolean isOtherExternalGlowActive(Player player) {
        if (player.hasPotionEffect(org.bukkit.potion.PotionEffectType.GLOWING)) {
            return true;
        }
        try {
            if (plugin.getPvpManager() != null && plugin.getPvpManager().getGlowManager() != null
                    && plugin.getPvpManager().getGlowManager().isGlowing(player.getUniqueId())) {
                return true;
            }
            if (plugin.getPvpManager() != null && plugin.getPvpManager().getCombatManager() != null
                    && plugin.getPvpManager().getCombatManager().isTagged(player.getUniqueId())) {
                return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public boolean holdsEgg(UUID uuid) {
        return eggHolders.contains(uuid);
    }

    public boolean holdsEgg(Player player) {
        return player != null && eggHolders.contains(player.getUniqueId());
    }

    public boolean isGlowing(Player player) {
        if (player == null) return false;
        if (!eggHolders.contains(player.getUniqueId())) return false;
        return !bypassManager.isActive(player);
    }

    public boolean hasAnyGlowing() {
        for (UUID uuid : eggHolders) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && isGlowing(p)) {
                return true;
            }
        }
        return false;
    }

    public boolean isPvpForced(Player player) {
        if (player == null) return false;
        if (!config.isPermanentPvp()) return false;
        if (!eggHolders.contains(player.getUniqueId())) return false;
        return !bypassManager.isActive(player);
    }

    public boolean isClaimBlocked(Player player) {
        // Drachenei-Träger dürfen Claims uneingeschränkt betreten.
        return false;
    }

    public Set<UUID> getEggHolders() {
        return Collections.unmodifiableSet(eggHolders);
    }
}
