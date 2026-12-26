package de.Z7534.ztone.clansystem.gui;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.Clan;
import de.Z7534.ztone.clansystem.models.ClanMember;
import de.Z7534.ztone.clansystem.models.Permission;
import de.Z7534.ztone.clansystem.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ClanChestGUI implements InventoryHolder {

    private static final Map<UUID, ClanChestGUI> openChests = new ConcurrentHashMap<>();
    private static final Map<Integer, Inventory> activeClanInventories = new ConcurrentHashMap<>();
    private static final Map<Integer, ItemStack[]> lastClanSnapshots = new ConcurrentHashMap<>();

    private final Ztone plugin;
    private final Player player;
    private final Clan clan;
    private final ClanMember member;
    private final boolean adminView;
    private final boolean canWithdraw;
    private Inventory inventory;
    private ItemStack[] originalContents;

    public ClanChestGUI(Ztone plugin, Player player, Clan clan) {
        this(plugin, player, clan, false);
    }

    public ClanChestGUI(Ztone plugin, Player player, Clan clan, boolean adminView) {
        this.plugin = plugin;
        this.player = player;
        this.clan = clan;
        this.adminView = adminView;
        this.member = clan.getMember(player.getUniqueId());
        this.canWithdraw = adminView
                || (member != null && member.hasPermission(Permission.CHEST_WITHDRAW));
    }

    public void open() {
        int expectedSize = clan.getChestSize();
        Inventory shared = activeClanInventories.get(clan.getId());
        if (shared != null && shared.getSize() != expectedSize) {
            for (HumanEntity viewer : new ArrayList<>(shared.getViewers())) {
                ItemStack cursor = viewer.getItemOnCursor();
                if (cursor != null && !cursor.getType().isAir()) {
                    viewer.setItemOnCursor(null);
                    if (viewer instanceof Player p) {
                        Map<Integer, ItemStack> leftover = p.getInventory().addItem(cursor);
                        for (ItemStack drop : leftover.values()) {
                            p.getWorld().dropItemNaturally(p.getLocation(), drop);
                        }
                    }
                }
                viewer.closeInventory();
            }
            clan.setChestContents(cloneContents(shared.getContents()));
            activeClanInventories.remove(clan.getId());
            shared = null;
        }
        if (shared == null) {
            String title = plugin.getMessageManager().getRaw("gui.chest");
            shared = Bukkit.createInventory(this, expectedSize, ColorUtils.colorize(title));

            ItemStack[] contents = clan.getChestContents();
            if (contents != null) {
                for (int i = 0; i < Math.min(contents.length, shared.getSize()); i++) {
                    shared.setItem(i, contents[i] != null ? contents[i].clone() : null);
                }
            }
            activeClanInventories.put(clan.getId(), shared);
            lastClanSnapshots.put(clan.getId(), cloneContents(shared.getContents()));
        }

        this.inventory = shared;
        this.originalContents = cloneContents(shared.getContents());

        player.openInventory(inventory);
        openChests.put(player.getUniqueId(), this);
    }

    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player clicker)) {
            return;
        }

        boolean allowWithdraw = adminView
                || (clan.getMember(clicker.getUniqueId()) != null
                && clan.getMember(clicker.getUniqueId()).hasPermission(Permission.CHEST_WITHDRAW));

        int rawSlot = event.getRawSlot();
        int topSize = inventory.getSize();

        if (!allowWithdraw) {
            if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
                event.setCancelled(true);
                plugin.getMessageManager().send(clicker, "chest.no-withdraw-access");
                return;
            }
            if (rawSlot >= 0 && rawSlot < topSize) {
                ItemStack current = inventory.getItem(rawSlot);
                if (current != null && !current.getType().isAir()) {
                    event.setCancelled(true);
                    plugin.getMessageManager().send(clicker, "chest.no-withdraw-access");
                    return;
                }
                if (event.getClick() == ClickType.NUMBER_KEY || event.getClick() == ClickType.SWAP_OFFHAND) {
                    event.setCancelled(true);
                    plugin.getMessageManager().send(clicker, "chest.no-withdraw-access");
                    return;
                }
            }
        }

        if (allowWithdraw && rawSlot >= 0 && rawSlot < topSize) {
            ItemStack clickedItem = inventory.getItem(rawSlot);
            if (clickedItem != null && !clickedItem.getType().isAir()) {
                if (plugin.getConfigManager().isChestLogging()) {
                    plugin.getDatabaseManager().logChestAction(clan.getId(), clicker.getUniqueId(),
                            "WITHDRAW", clickedItem.clone());
                }
            }
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (inventory != null) {
                ItemStack[] contents = new ItemStack[inventory.getSize()];
                for (int i = 0; i < inventory.getSize(); i++) {
                    ItemStack it = inventory.getItem(i);
                    contents[i] = it != null ? it.clone() : null;
                }
                clan.setChestContents(contents);
            }
        });
    }

    public void handleDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player clicker)) {
            return;
        }

        boolean allowWithdraw = adminView
                || (clan.getMember(clicker.getUniqueId()) != null
                && clan.getMember(clicker.getUniqueId()).hasPermission(Permission.CHEST_WITHDRAW));

        int topSize = inventory.getSize();
        boolean affectsTop = false;
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < topSize) {
                affectsTop = true;
                break;
            }
        }

        if (affectsTop && !allowWithdraw) {
            event.setCancelled(true);
            plugin.getMessageManager().send(clicker, "chest.no-withdraw-access");
            return;
        }

        if (affectsTop) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (inventory != null) {
                    ItemStack[] contents = new ItemStack[inventory.getSize()];
                    for (int i = 0; i < inventory.getSize(); i++) {
                        ItemStack it = inventory.getItem(i);
                        contents[i] = it != null ? it.clone() : null;
                    }
                    clan.setChestContents(contents);
                }
            });
        }
    }

    public void handleClose(InventoryCloseEvent event) {
        if (inventory == null || !event.getInventory().equals(inventory)) return;
        Player closer = (event.getPlayer() instanceof Player p) ? p : this.player;

        ItemStack[] contents = new ItemStack[inventory.getSize()];
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack it = inventory.getItem(i);
            contents[i] = it != null ? it.clone() : null;
        }
        ItemStack[] baseline = lastClanSnapshots.get(clan.getId());
        if (baseline == null) {
            baseline = originalContents;
        }
        boolean changed = !contentsEqual(baseline, contents);
        if (changed) {
            clan.setChestContents(contents);
            plugin.getClanManager().saveClanChest(clan);
        }

        long itemsBefore = countItems(baseline);
        long itemsAfter = countItems(contents);

        if (!adminView && changed) {
            if (plugin.getActivityLogManager() != null) {
                plugin.getActivityLogManager().logChestDiff(clan, closer, baseline, contents);
            }
            if (itemsAfter > itemsBefore) {
                clan.broadcastMessage(plugin.getMessageManager().get("chest.deposit",
                        de.Z7534.ztone.clansystem.managers.MessageManager.of("player", closer.getName())));
            } else if (itemsAfter < itemsBefore) {
                clan.broadcastMessage(plugin.getMessageManager().get("chest.withdraw",
                        de.Z7534.ztone.clansystem.managers.MessageManager.of("player", closer.getName())));
            }
        }

        if (changed) {
            lastClanSnapshots.put(clan.getId(), cloneContents(contents));
        }
        this.originalContents = cloneContents(contents);

        openChests.remove(closer.getUniqueId());

        if (inventory.getViewers().size() <= 1) {
            activeClanInventories.remove(clan.getId());
            lastClanSnapshots.remove(clan.getId());
        }
    }

    public static void closeForPlayer(UUID playerUuid) {
        if (playerUuid == null) return;
        ClanChestGUI gui = openChests.get(playerUuid);
        if (gui == null) return;
        Player p = Bukkit.getPlayer(playerUuid);
        if (p != null && p.isOnline()) {
            returnCursorItem(p);
            p.closeInventory();
        } else {
            openChests.remove(playerUuid);
        }
    }

    public static void closeForClan(int clanId) {
        Inventory inv = activeClanInventories.remove(clanId);
        lastClanSnapshots.remove(clanId);
        if (inv != null) {
            for (HumanEntity viewer : new ArrayList<>(inv.getViewers())) {
                returnCursorItem(viewer);
                openChests.remove(viewer.getUniqueId());
                viewer.closeInventory();
            }
        }
        openChests.entrySet().removeIf(entry -> {
            if (entry.getValue().getClan().getId() == clanId) {
                Player p = Bukkit.getPlayer(entry.getKey());
                if (p != null && p.isOnline()) {
                    returnCursorItem(p);
                    p.closeInventory();
                }
                return true;
            }
            return false;
        });
    }

    private static void returnCursorItem(HumanEntity viewer) {
        ItemStack cursor = viewer.getItemOnCursor();
        if (cursor != null && !cursor.getType().isAir()) {
            viewer.setItemOnCursor(null);
            if (viewer instanceof Player p) {
                Map<Integer, ItemStack> leftover = p.getInventory().addItem(cursor);
                for (ItemStack drop : leftover.values()) {
                    p.getWorld().dropItemNaturally(p.getLocation(), drop);
                }
            }
        }
    }

    private static boolean contentsEqual(ItemStack[] a, ItemStack[] b) {
        int lenA = a == null ? 0 : a.length;
        int lenB = b == null ? 0 : b.length;
        int max = Math.max(lenA, lenB);
        for (int i = 0; i < max; i++) {
            ItemStack itemA = (i < lenA && a[i] != null && !a[i].getType().isAir()) ? a[i] : null;
            ItemStack itemB = (i < lenB && b[i] != null && !b[i].getType().isAir()) ? b[i] : null;
            if (!java.util.Objects.equals(itemA, itemB)) {
                return false;
            }
        }
        return true;
    }

    public static void closeAllOpenChests(Ztone plugin) {
        for (Map.Entry<Integer, Inventory> entry : new ArrayList<>(activeClanInventories.entrySet())) {
            int clanId = entry.getKey();
            Inventory inv = entry.getValue();

            for (HumanEntity viewer : new ArrayList<>(inv.getViewers())) {
                ItemStack cursor = viewer.getItemOnCursor();
                if (cursor != null && !cursor.getType().isAir()) {
                    viewer.setItemOnCursor(null);
                    if (viewer instanceof Player p) {
                        Map<Integer, ItemStack> leftover = p.getInventory().addItem(cursor);
                        for (ItemStack drop : leftover.values()) {
                            p.getWorld().dropItemNaturally(p.getLocation(), drop);
                        }
                    }
                }
                viewer.closeInventory();
            }

            if (plugin != null) {
                Clan clan = plugin.getClanManager().getClan(clanId);
                if (clan != null) {
                    ItemStack[] contents = new ItemStack[inv.getSize()];
                    for (int i = 0; i < inv.getSize(); i++) {
                        ItemStack it = inv.getItem(i);
                        contents[i] = it != null ? it.clone() : null;
                    }
                    clan.setChestContents(contents);
                    plugin.getDatabaseManager().saveChestSync(clan.getId(), contents);
                }
            }
        }
        activeClanInventories.clear();
        openChests.clear();
        lastClanSnapshots.clear();
    }

    public static void closeAllOpenChests() {
        closeAllOpenChests(null);
    }

    private static ItemStack[] cloneContents(ItemStack[] items) {
        if (items == null) return new ItemStack[0];
        ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            copy[i] = items[i] != null ? items[i].clone() : null;
        }
        return copy;
    }

    private long countItems(ItemStack[] items) {
        long total = 0;
        if (items == null) {
            return 0;
        }
        for (ItemStack item : items) {
            if (item != null && !item.getType().isAir()) {
                total += item.getAmount();
            }
        }
        return total;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public Clan getClan() {
        return clan;
    }

    public Player getPlayer() {
        return player;
    }

    public static ClanChestGUI getOpenChest(Player player) {
        return openChests.get(player.getUniqueId());
    }

    public static boolean hasOpenChest(Player player) {
        return openChests.containsKey(player.getUniqueId());
    }

    public static void removeOpenChest(Player player) {
        openChests.remove(player.getUniqueId());
    }
}
