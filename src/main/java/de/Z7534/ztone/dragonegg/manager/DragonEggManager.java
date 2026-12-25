package de.Z7534.ztone.dragonegg.manager;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.dragonegg.config.DragonEggConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DragonEggManager {

    public record PlacedEggData(@Nullable String owner, @Nullable String date) {}

    private final Ztone plugin;
    private final DragonEggConfig config;
    private final DragonEggBypassManager bypassManager;

    private final Set<UUID> eggHolders = ConcurrentHashMap.newKeySet();
    private final Map<String, PlacedEggData> placedEggs = new ConcurrentHashMap<>();
    private final File placedEggsFile;
    private BukkitTask scanTask;

    public DragonEggManager(Ztone plugin, DragonEggConfig config, DragonEggBypassManager bypassManager) {
        this.plugin = plugin;
        this.config = config;
        this.bypassManager = bypassManager;
        this.placedEggsFile = new File(plugin.getDataFolder(), "dragonegg/placed-eggs.yml");
    }

    public void start() {
        loadPlacedEggs();
        this.scanTask = Bukkit.getScheduler().runTaskTimer(plugin, this::scanAllOnlinePlayers, 20L, 20L);
    }

    public void stop() {
        if (scanTask != null) {
            scanTask.cancel();
            scanTask = null;
        }
        savePlacedEggs();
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
            if (config.isFixedLore()) {
                syncPlayerEggs(player, null);
            }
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

    // ==================== FESTE LORE & RELOAD-SYNC ====================

    public int syncAllOnlineAndWorldEggs(@Nullable DragonEggConfig.EggMatcherSnapshot preReloadMatcher) {
        if (!config.isFixedLore()) return 0;
        int updated = 0;

        for (Player player : Bukkit.getOnlinePlayers()) {
            updated += syncPlayerEggs(player, preReloadMatcher);
        }

        for (World world : Bukkit.getWorlds()) {
            for (Item itemEntity : world.getEntitiesByClass(Item.class)) {
                ItemStack stack = itemEntity.getItemStack();
                int changed = syncEggItem(stack, preReloadMatcher, null);
                if (changed > 0) {
                    itemEntity.setItemStack(stack);
                    updated += changed;
                }
            }
        }

        return updated;
    }

    public int syncPlayerEggs(Player player, @Nullable DragonEggConfig.EggMatcherSnapshot preReloadMatcher) {
        if (player == null || !player.isOnline() || !config.isFixedLore()) return 0;
        int updated = 0;
        String ownerFallback = player.getName();

        try {
            ItemStack cursor = player.getItemOnCursor();
            int changed = syncEggItem(cursor, preReloadMatcher, ownerFallback);
            if (changed > 0) {
                player.setItemOnCursor(cursor);
                updated += changed;
            }
        } catch (Throwable ignored) {}

        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            int changed = syncEggItem(item, preReloadMatcher, ownerFallback);
            if (changed > 0) {
                inv.setItem(i, item);
                updated += changed;
            }
        }

        if (updated > 0) {
            player.updateInventory();
        }
        return updated;
    }

    public int syncEggItem(@Nullable ItemStack item,
                           @Nullable DragonEggConfig.EggMatcherSnapshot preReloadMatcher,
                           @Nullable String fallbackOwner) {
        if (item == null || item.isEmpty()) return 0;

        Material type = item.getType();
        if (type == Material.DRAGON_EGG) {
            boolean matches = config.isSecuredEgg(item)
                    || (preReloadMatcher != null && config.matchesSnapshot(item, preReloadMatcher));
            if (matches && config.applyConfiguredMeta(item, fallbackOwner, null)) {
                return 1;
            }
            return 0;
        }

        if (!isContainerMaterial(type) || !item.hasItemMeta()) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BlockStateMeta bsm && bsm.hasBlockState()) {
            BlockState state = bsm.getBlockState();
            if (state instanceof Container container) {
                Inventory inv = container.getInventory();
                int updated = 0;
                for (int i = 0; i < inv.getSize(); i++) {
                    ItemStack inner = inv.getItem(i);
                    int changed = syncEggItem(inner, preReloadMatcher, fallbackOwner);
                    if (changed > 0) {
                        inv.setItem(i, inner);
                        updated += changed;
                    }
                }
                if (updated > 0) {
                    bsm.setBlockState(container);
                    item.setItemMeta(bsm);
                }
                return updated;
            }
        } else if (meta instanceof BundleMeta bundleMeta) {
            List<ItemStack> items = new ArrayList<>(bundleMeta.getItems());
            int updated = 0;
            for (ItemStack inner : items) {
                updated += syncEggItem(inner, preReloadMatcher, fallbackOwner);
            }
            if (updated > 0) {
                bundleMeta.setItems(items);
                item.setItemMeta(bundleMeta);
            }
            return updated;
        }

        return 0;
    }

    // ==================== PLATZIERTE DRACHENEIER (PERSISTENT) ====================

    public static String blockKey(UUID worldUid, int x, int y, int z) {
        return worldUid + ":" + x + ":" + y + ":" + z;
    }

    private static @Nullable String blockKey(@Nullable Block block) {
        if (block == null || block.getWorld() == null) return null;
        return blockKey(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
    }

    public void trackPlacedEgg(Block block, @Nullable String owner, @Nullable String date) {
        String key = blockKey(block);
        if (key == null) return;
        placedEggs.put(key, new PlacedEggData(owner, date));
        savePlacedEggs();
    }

    public void movePlacedEgg(Block from, Block to) {
        String fromKey = blockKey(from);
        String toKey = blockKey(to);
        if (fromKey == null || toKey == null) return;
        PlacedEggData data = placedEggs.remove(fromKey);
        if (data != null) {
            placedEggs.put(toKey, data);
            savePlacedEggs();
        }
    }

    public @Nullable PlacedEggData untrackPlacedEgg(Block block) {
        String key = blockKey(block);
        if (key == null) return null;
        PlacedEggData removed = placedEggs.remove(key);
        if (removed != null) {
            savePlacedEggs();
        }
        return removed;
    }

    public void cleanupIfNotEgg(Block block) {
        if (block == null) return;
        if (block.getType() != Material.DRAGON_EGG) {
            untrackPlacedEgg(block);
        }
    }

    public @Nullable PlacedEggData findAndUntrackNear(@Nullable Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        Block center = loc.getBlock();

        // 1. Exakter Block zuerst
        String centerKey = blockKey(center);
        if (centerKey != null && placedEggs.containsKey(centerKey) && center.getType() != Material.DRAGON_EGG) {
            return untrackPlacedEgg(center);
        }

        // 2. Unmittelbare Nachbarn (z. B. Kolben-Push / Explosion / leichter Spawn-Offset)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    Block neighbor = center.getRelative(dx, dy, dz);
                    String nKey = blockKey(neighbor);
                    if (nKey != null && placedEggs.containsKey(nKey) && neighbor.getType() != Material.DRAGON_EGG) {
                        return untrackPlacedEgg(neighbor);
                    }
                }
            }
        }
        return null;
    }

    private void loadPlacedEggs() {
        placedEggs.clear();
        if (!placedEggsFile.isFile()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(placedEggsFile);
        ConfigurationSection sec = yaml.getConfigurationSection("placed");
        if (sec == null) return;
        for (String key : sec.getKeys(false)) {
            ConfigurationSection entry = sec.getConfigurationSection(key);
            if (entry != null) {
                placedEggs.put(key, new PlacedEggData(
                        entry.getString("owner"),
                        entry.getString("date")
                ));
            }
        }
    }

    private void savePlacedEggs() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, PlacedEggData> entry : placedEggs.entrySet()) {
            String base = "placed." + entry.getKey();
            PlacedEggData data = entry.getValue();
            yaml.set(base + ".tracked", true);
            yaml.set(base + ".owner", data != null ? data.owner() : null);
            yaml.set(base + ".date", data != null ? data.date() : null);
        }
        try {
            File parent = placedEggsFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            yaml.save(placedEggsFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Konnte dragonegg/placed-eggs.yml nicht speichern: " + e.getMessage());
        }
    }
}
