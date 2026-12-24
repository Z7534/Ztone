package de.Z7534.ztone.dragonegg.listener;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.dragonegg.config.DragonEggConfig;
import de.Z7534.ztone.dragonegg.gui.DragonEggQuestGui;
import de.Z7534.ztone.dragonegg.manager.DragonEggBypassManager;
import de.Z7534.ztone.dragonegg.manager.DragonEggManager;
import de.Z7534.ztone.dragonegg.manager.DragonEggQuestManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DragonEggListener implements Listener {

    private final Ztone plugin;
    private final DragonEggConfig config;
    private final DragonEggManager manager;
    private final DragonEggBypassManager bypassManager;
    private final DragonEggQuestManager questManager;

    public DragonEggListener(Ztone plugin, DragonEggConfig config, DragonEggManager manager,
                             DragonEggBypassManager bypassManager, DragonEggQuestManager questManager) {
        this.plugin = plugin;
        this.config = config;
        this.manager = manager;
        this.bypassManager = bypassManager;
        this.questManager = questManager;
    }

    private final Set<UUID> pendingChecks = ConcurrentHashMap.newKeySet();

    private void scheduleCheck(Player player) {
        if (player == null || !player.isOnline() || !plugin.isEnabled()) return;

        UUID uuid = player.getUniqueId();
        if (!pendingChecks.add(uuid)) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            pendingChecks.remove(uuid);
            if (!player.isOnline()) return;

            if (plugin.getClaims() != null && plugin.getClaims().getBanEnforcer() != null
                    && plugin.getClaims().getBanEnforcer().isEvicting(uuid)) {
                return;
            }

            manager.updatePlayer(player);
        }, 1L);
    }

    private boolean isBundle(ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        return item.getType().name().endsWith("BUNDLE");
    }

    private final java.util.Map<java.util.UUID, Long> lastStoreWarning = new java.util.concurrent.ConcurrentHashMap<>();

    private void sendCannotStore(Player player) {
        long now = System.currentTimeMillis();
        Long last = lastStoreWarning.get(player.getUniqueId());
        if (last != null && now - last < 250L) return;
        lastStoreWarning.put(player.getUniqueId(), now);
        player.sendMessage(config.getMessage("cannot-store"));
    }

    private boolean isBlockedBlockContainer(Material type) {
        if (type.name().endsWith("_SHELF")) {
            return true;
        }
        return switch (type) {
            case DECORATED_POT, CHISELED_BOOKSHELF, CAMPFIRE, SOUL_CAMPFIRE,
                    COMPOSTER, JUKEBOX, LECTERN, FLOWER_POT, RESPAWN_ANCHOR -> true;
            default -> false;
        };
    }

    private boolean isBlockedEntityContainer(Entity entity) {
        return entity instanceof ItemFrame
                || entity instanceof ArmorStand
                || entity instanceof Allay
                || entity instanceof ChestedHorse
                || entity instanceof ChestBoat
                || entity instanceof org.bukkit.entity.minecart.StorageMinecart
                || entity instanceof org.bukkit.entity.minecart.HopperMinecart
                || entity instanceof Fox
                || entity instanceof Dolphin;
    }

    // ==================== CONTAINER-SPERRE (konfigurierbar via block-containers) ====================

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClickProtect(InventoryClickEvent event) {
        if (!config.isBlockContainers()) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (bypassManager.isActive(player)) return;

        Inventory topInv = event.getView().getTopInventory();
        if (topInv.getHolder(false) instanceof DragonEggQuestGui.QuestHolder
                || topInv.getHolder(false) instanceof DragonEggQuestGui.VaultHolder) {
            return;
        }
        int topSize = topInv.getSize();
        int rawSlot = event.getRawSlot();
        boolean clickedTop = rawSlot >= 0 && rawSlot < topSize;
        boolean isExternalTop = topInv.getType() != InventoryType.CRAFTING;

        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();

        // 1. Bundle-Interaktion im eigenen Inventar (Ei in Bundle oder Bundle auf Ei)
        if ((isBundle(cursor) && manager.isOrContainsEgg(current))
                || (manager.isOrContainsEgg(cursor) && isBundle(current))) {
            event.setCancelled(true);
            player.sendMessage(config.getMessage("cannot-store"));
            return;
        }

        // 2. Shift-Click aus Spieler-Inventar in externen Container (Kisten, Enderchest, Werkbank, Backpacks, Plugin-GUIs)
        if (event.isShiftClick() && !clickedTop && isExternalTop) {
            if (manager.isOrContainsEgg(current)) {
                event.setCancelled(true);
                player.sendMessage(config.getMessage("cannot-store"));
                return;
            }
        }

        // 3. Direkter Klick in Top-Inventar (externer Container ODER 2x2 Crafting-Grid im Spielerinventar)
        if (clickedTop) {
            if (manager.isOrContainsEgg(cursor)) {
                event.setCancelled(true);
                player.sendMessage(config.getMessage("cannot-store"));
                return;
            }

            if (event.getClick() == ClickType.NUMBER_KEY) {
                int hotbarButton = event.getHotbarButton();
                if (hotbarButton >= 0 && hotbarButton < 9) {
                    ItemStack hotbarItem = player.getInventory().getItem(hotbarButton);
                    if (manager.isOrContainsEgg(hotbarItem)) {
                        event.setCancelled(true);
                        player.sendMessage(config.getMessage("cannot-store"));
                        return;
                    }
                }
            }

            if (event.getClick() == ClickType.SWAP_OFFHAND) {
                ItemStack offhand = player.getInventory().getItemInOffHand();
                if (manager.isOrContainsEgg(offhand)) {
                    event.setCancelled(true);
                    player.sendMessage(config.getMessage("cannot-store"));
                    return;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryDragProtect(InventoryDragEvent event) {
        if (!config.isBlockContainers()) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (bypassManager.isActive(player)) return;

        if (!manager.isOrContainsEgg(event.getOldCursor())) {
            return;
        }

        Inventory topInv = event.getView().getTopInventory();
        if (topInv.getHolder(false) instanceof DragonEggQuestGui.QuestHolder
                || topInv.getHolder(false) instanceof DragonEggQuestGui.VaultHolder) {
            return;
        }
        int topSize = topInv.getSize();
        for (int slot : event.getRawSlots()) {
            if (slot < topSize) {
                event.setCancelled(true);
                player.sendMessage(config.getMessage("cannot-store"));
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryMoveItem(InventoryMoveItemEvent event) {
        if (!config.isBlockContainers()) return;
        if (manager.isOrContainsEgg(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryPickupItem(InventoryPickupItemEvent event) {
        if (!config.isBlockContainers()) return;
        if (manager.isOrContainsEgg(event.getItem().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (!config.isBlockContainers()) return;
        Player player = event.getPlayer();
        if (bypassManager.isActive(player)) return;
        if (!isBlockedEntityContainer(event.getRightClicked())) return;

        ItemStack used = event.getHand() == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();

        if (manager.isOrContainsEgg(used)) {
            event.setCancelled(true);
            sendCannotStore(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (!config.isBlockContainers()) return;
        Player player = event.getPlayer();
        if (bypassManager.isActive(player)) return;
        if (!isBlockedEntityContainer(event.getRightClicked())) return;

        ItemStack used = event.getHand() == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();

        if (manager.isOrContainsEgg(used)) {
            event.setCancelled(true);
            sendCannotStore(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractSpecialBlock(PlayerInteractEvent event) {
        if (!config.isBlockContainers()) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block clicked = event.getClickedBlock();
        if (clicked == null || !isBlockedBlockContainer(clicked.getType())) return;

        Player player = event.getPlayer();
        if (bypassManager.isActive(player)) return;

        ItemStack used = event.getHand() == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();

        if (manager.isOrContainsEgg(used)) {
            event.setCancelled(true);
            player.sendMessage(config.getMessage("cannot-store"));
        }
    }

    // ==================== QUEST- & VAULT-GUI ====================

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuestOrVaultGuiClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof DragonEggQuestGui.QuestHolder) {
            event.setCancelled(true);
            return;
        }
        if (top.getHolder() instanceof DragonEggQuestGui.VaultHolder) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player admin) || !questManager.isAdmin(admin)) {
                return;
            }
            int rawSlot = event.getRawSlot();
            if (rawSlot < 0 || rawSlot >= top.getSize()) {
                return;
            }
            ItemStack clicked = top.getItem(rawSlot);
            if (clicked == null || clicked.getType().isAir()) {
                return;
            }
            ItemStack taken = questManager.takeFromVault(rawSlot);
            if (taken != null) {
                admin.getInventory().addItem(taken).values()
                        .forEach(rem -> admin.getWorld().dropItemNaturally(admin.getLocation(), rem));
                admin.sendMessage(config.getMessage("vault-taken"));
                if (questManager.isVaultEmpty()) {
                    admin.closeInventory();
                } else {
                    DragonEggQuestGui.openVaultGui(admin, questManager);
                }
                scheduleCheck(admin);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuestOrVaultGuiDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof DragonEggQuestGui.QuestHolder
                || top.getHolder() instanceof DragonEggQuestGui.VaultHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreakQuest(BlockBreakEvent event) {
        questManager.recordBlockBreak(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobPickupEgg(EntityPickupItemEvent event) {
        if (!config.isBlockContainers()) return;
        if (event.getEntity() instanceof Player) return;
        if (manager.isOrContainsEgg(event.getItem().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeathQuest(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Mob)) return;
        Player killer = event.getEntity().getKiller();
        if (killer != null) {
            questManager.recordMobKill(killer);
        }
    }

    // ==================== GLOW-, PVP- & CLAIM-TRACKING ====================

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (bypassManager.handleJoin(player)) {
            player.sendMessage(config.getMessage("bypass-auto-join"));
        }
        questManager.handleJoin(player);
        scheduleCheck(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        pendingChecks.remove(uuid);
        lastStoreWarning.remove(uuid);
        questManager.handleQuit(player);
        bypassManager.reset(uuid);
        manager.handleQuit(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        scheduleCheck(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        scheduleCheck(event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            scheduleCheck(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        scheduleCheck(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            scheduleCheck(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            scheduleCheck(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            scheduleCheck(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        scheduleCheck(event.getPlayer());
    }
}
