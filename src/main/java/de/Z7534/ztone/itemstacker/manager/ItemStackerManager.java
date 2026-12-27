package de.Z7534.ztone.itemstacker.manager;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.itemstacker.config.ItemStackerConfig;
import de.Z7534.ztone.util.SmallCapsUtil;
import de.Z7534.ztone.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.text.NumberFormat;
import java.util.*;

public class ItemStackerManager {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final int NO_PICKUP_DELAY_THRESHOLD = 32000;

    private final Ztone plugin;
    private final ItemStackerConfig config;
    private final NamespacedKey amountKey;
    private final ThreadLocal<Boolean> spawningRemainder = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private BukkitTask mergeTask;

    public record Stats(int entityCount, long totalItems) {}
    public record MergeResult(int mergedEntities, int activeEntities) {}

    public ItemStackerManager(Ztone plugin, ItemStackerConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.amountKey = new NamespacedKey(plugin, "itemstacker_amount");
    }

    public void start() {
        stop();
        int interval = config.getMergeIntervalTicks();
        if (interval > 0) {
            this.mergeTask = Bukkit.getScheduler().runTaskTimer(plugin, this::mergeAllWorlds, interval, interval);
        }
    }

    public void stop() {
        if (mergeTask != null) {
            mergeTask.cancel();
            mergeTask = null;
        }
    }

    public boolean isSpawningRemainder() {
        return Boolean.TRUE.equals(spawningRemainder.get());
    }

    public void runWithRemainderGuard(Runnable action) {
        spawningRemainder.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            spawningRemainder.set(Boolean.FALSE);
        }
    }

    public boolean isStackableEntity(Item item) {
        if (item == null || !item.isValid() || item.isDead()) {
            return false;
        }
        if (config.isWorldDisabled(item.getWorld().getName())) {
            return false;
        }
        if (!item.canPlayerPickup() || item.getPickupDelay() >= NO_PICKUP_DELAY_THRESHOLD) {
            return false;
        }
        ItemStack stack = item.getItemStack();
        if (stack == null || stack.getType() == Material.AIR || stack.getAmount() <= 0) {
            return false;
        }
        return !config.isBlacklisted(stack.getType());
    }

    public boolean canStackTogether(Item target, Item source) {
        if (target == null || source == null || target == source) {
            return false;
        }
        if (target.getUniqueId().equals(source.getUniqueId())) {
            return false;
        }
        if (!isStackableEntity(target) || !isStackableEntity(source)) {
            return false;
        }
        if (!Objects.equals(target.getOwner(), source.getOwner())) {
            return false;
        }
        if (!target.getItemStack().isSimilar(source.getItemStack())) {
            return false;
        }
        if (!config.isUnlimited()) {
            int targetAmount = getStackedAmount(target);
            return targetAmount < config.getMaxStackSize();
        }
        return getStackedAmount(target) < Integer.MAX_VALUE;
    }

    public boolean hasStackedTag(Item item) {
        if (item == null) return false;
        return item.getPersistentDataContainer().has(amountKey, PersistentDataType.INTEGER);
    }

    public int getStackedAmount(Item item) {
        if (item == null) return 0;
        Integer stored = item.getPersistentDataContainer().get(amountKey, PersistentDataType.INTEGER);
        int vanilla = item.getItemStack() != null ? item.getItemStack().getAmount() : 0;
        if (stored != null && stored > 0) {
            return stored;
        }
        return Math.max(0, vanilla);
    }

    public void setStackedAmount(Item item, int totalAmount) {
        if (item == null || !item.isValid() || item.isDead()) {
            return;
        }
        if (totalAmount <= 0) {
            item.remove();
            return;
        }

        ItemStack stack = item.getItemStack();
        if (stack == null || stack.getType() == Material.AIR) {
            item.remove();
            return;
        }

        int maxVanilla = Math.max(1, stack.getMaxStackSize());
        int safeVanillaAmount = Math.min(totalAmount, maxVanilla);
        if (stack.getAmount() != safeVanillaAmount) {
            stack.setAmount(safeVanillaAmount);
            item.setItemStack(stack);
        }

        PersistentDataContainer pdc = item.getPersistentDataContainer();
        if (totalAmount > 1) {
            pdc.set(amountKey, PersistentDataType.INTEGER, totalAmount);
        } else {
            pdc.remove(amountKey);
        }

        updateDisplay(item, totalAmount);
    }

    public void clearStackedData(Item item) {
        if (item == null) return;
        item.getPersistentDataContainer().remove(amountKey);
        item.customName(null);
        item.setCustomNameVisible(false);
    }

    public void updateDisplay(Item item) {
        if (item == null || !item.isValid() || item.isDead()) return;
        updateDisplay(item, getStackedAmount(item));
    }

    public void updateDisplay(Item item, int amount) {
        if (item == null || !item.isValid() || item.isDead()) return;
        if (!config.isDisplayEnabled() || amount < config.getDisplayMinAmount()) {
            if (hasStackedTag(item) || item.isCustomNameVisible()) {
                item.customName(null);
                item.setCustomNameVisible(false);
            }
            return;
        }

        String itemName = resolveItemDisplayName(item.getItemStack());
        Component display = formatDisplay(config.getDisplayFormat(), amount, itemName, config.isDisplaySmallCaps());
        item.customName(display);
        item.setCustomNameVisible(true);
    }

    /**
     * Resets the vanilla item despawn timer (5 min / server despawn rate) back to tick 1
     * without affecting items that explicitly have unlimited lifetime or disabled aging.
     *
     * @return true if the despawn timer was reset.
     */
    public static boolean resetDespawnTimer(Item item) {
        if (item == null || !item.isValid() || item.isDead()) {
            return false;
        }
        try {
            if (item.isUnlimitedLifetime() || !item.willAge()) {
                return false;
            }
            item.setTicksLived(1);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Merges source into target.
     *
     * @return true if source was completely consumed (and removed), false if a remainder stays in source or merge was not possible.
     */
    public boolean mergeInto(Item target, Item source) {
        if (!canStackTogether(target, source)) {
            return false;
        }

        int targetAmount = getStackedAmount(target);
        int sourceAmount = getStackedAmount(source);
        if (sourceAmount <= 0) {
            source.remove();
            return true;
        }

        int maxCap = config.isUnlimited() ? Integer.MAX_VALUE : config.getMaxStackSize();
        long available = (long) maxCap - (long) targetAmount;
        if (available <= 0) {
            return false;
        }

        int toMove = (int) Math.min((long) sourceAmount, available);
        int newTargetAmount = targetAmount + toMove;
        int remainingSource = sourceAmount - toMove;

        setStackedAmount(target, newTargetAmount);
        if (config.isResetDespawnTimerOnMerge()) {
            resetDespawnTimer(target);
        }

        if (remainingSource <= 0) {
            source.remove();
            return true;
        } else {
            setStackedAmount(source, remainingSource);
            return false;
        }
    }

    /**
     * Attempts to merge a newly spawned item into any nearby compatible item.
     *
     * @return true if the spawned item was completely absorbed into nearby stacks.
     */
    public boolean tryMergeSpawned(Item spawned) {
        if (!isStackableEntity(spawned)) {
            return false;
        }
        double radius = config.getMergeRadius();
        List<Entity> nearby = spawned.getNearbyEntities(radius, radius, radius);
        for (Entity entity : nearby) {
            if (!(entity instanceof Item candidate)) continue;
            if (!canStackTogether(candidate, spawned)) continue;

            boolean consumed = mergeInto(candidate, spawned);
            if (consumed) {
                return true;
            }
        }
        // Not completely consumed -> ensure PDC & Display are synced on spawned item
        int current = getStackedAmount(spawned);
        if (current >= config.getDisplayMinAmount()) {
            setStackedAmount(spawned, current);
        }
        return false;
    }

    public MergeResult mergeAllWorlds() {
        int merged = 0;
        int active = 0;
        double radius = config.getMergeRadius();
        double radiusSq = radius * radius;

        for (World world : Bukkit.getWorlds()) {
            if (config.isWorldDisabled(world.getName())) continue;

            List<Item> items = new ArrayList<>(world.getEntitiesByClass(Item.class));
            if (items.size() < 2) {
                for (Item it : items) {
                    if (isStackableEntity(it)) {
                        active++;
                        updateDisplay(it);
                    }
                }
                continue;
            }

            // Spatial grid bucket to keep sweeps O(n) instead of O(n^2)
            double cellSize = Math.max(1.0, radius);
            Map<Long, List<Item>> grid = new HashMap<>();
            List<Item> validItems = new ArrayList<>(items.size());

            for (Item item : items) {
                if (!isStackableEntity(item)) continue;
                validItems.add(item);
                int cx = (int) Math.floor(item.getLocation().getX() / cellSize);
                int cz = (int) Math.floor(item.getLocation().getZ() / cellSize);
                grid.computeIfAbsent(packCell(cx, cz), k -> new ArrayList<>(4)).add(item);
            }

            for (Item target : validItems) {
                if (!target.isValid() || target.isDead()) continue;
                if (!config.isUnlimited() && getStackedAmount(target) >= config.getMaxStackSize()) {
                    continue;
                }

                int cx = (int) Math.floor(target.getLocation().getX() / cellSize);
                int cz = (int) Math.floor(target.getLocation().getZ() / cellSize);

                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        List<Item> bucket = grid.get(packCell(cx + dx, cz + dz));
                        if (bucket == null) continue;
                        for (Item other : bucket) {
                            if (other == target || !other.isValid() || other.isDead()) continue;
                            if (target.getLocation().distanceSquared(other.getLocation()) > radiusSq) continue;
                            if (!canStackTogether(target, other)) continue;

                            if (mergeInto(target, other)) {
                                merged++;
                            }
                            if (!config.isUnlimited() && getStackedAmount(target) >= config.getMaxStackSize()) {
                                break;
                            }
                        }
                    }
                }
            }

            for (Item it : validItems) {
                if (it.isValid() && !it.isDead()) {
                    active++;
                }
            }
        }
        return new MergeResult(merged, active);
    }

    public void refreshAllDisplays() {
        for (World world : Bukkit.getWorlds()) {
            for (Item item : world.getEntitiesByClass(Item.class)) {
                if (item.isValid() && !item.isDead() && (hasStackedTag(item) || isStackableEntity(item))) {
                    updateDisplay(item);
                }
            }
        }
    }

    public Stats collectStats() {
        int entities = 0;
        long total = 0;
        for (World world : Bukkit.getWorlds()) {
            if (config.isWorldDisabled(world.getName())) continue;
            for (Item item : world.getEntitiesByClass(Item.class)) {
                if (item.isValid() && !item.isDead() && isStackableEntity(item)) {
                    entities++;
                    total += getStackedAmount(item);
                }
            }
        }
        return new Stats(entities, total);
    }

    public static int calculateInventorySpace(ItemStack[] contents, ItemStack template) {
        if (contents == null || template == null || template.getType() == Material.AIR) {
            return 0;
        }
        int maxStack = Math.max(1, template.getMaxStackSize());
        long space = 0;
        for (ItemStack slot : contents) {
            if (slot == null || slot.getType() == Material.AIR) {
                space += maxStack;
            } else if (slot.isSimilar(template) && slot.getAmount() < maxStack) {
                space += (maxStack - slot.getAmount());
            }
            if (space >= Integer.MAX_VALUE) {
                return Integer.MAX_VALUE;
            }
        }
        return (int) space;
    }

    public static int addItemsToInventory(Inventory inventory, ItemStack template, int amountToAdd) {
        if (inventory == null || template == null || amountToAdd <= 0) {
            return 0;
        }
        int maxStack = Math.max(1, template.getMaxStackSize());
        int remaining = amountToAdd;
        int leftoverTotal = 0;

        while (remaining > 0) {
            int batch = Math.min(remaining, maxStack);
            ItemStack give = template.clone();
            give.setAmount(batch);
            Map<Integer, ItemStack> overflow = inventory.addItem(give);
            if (!overflow.isEmpty()) {
                for (ItemStack left : overflow.values()) {
                    if (left != null) {
                        leftoverTotal += left.getAmount();
                    }
                }
                // Inventory is full -> remaining unattempted items also stay as leftover
                leftoverTotal += (remaining - batch);
                break;
            }
            remaining -= batch;
        }
        return amountToAdd - leftoverTotal;
    }

    public static String resolveItemDisplayName(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) {
            return "Item";
        }
        if (stack.hasItemMeta()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                if (meta.hasDisplayName() && meta.displayName() != null) {
                    String plain = PLAIN.serialize(meta.displayName()).trim();
                    if (!plain.isEmpty()) return plain;
                }
                if (meta.hasItemName()) {
                    String plain = PLAIN.serialize(meta.itemName()).trim();
                    if (!plain.isEmpty()) return plain;
                }
            }
        }
        return prettifyMaterial(stack.getType());
    }

    public static String prettifyMaterial(Material material) {
        if (material == null || material == Material.AIR) {
            return "Item";
        }
        String[] parts = material.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    public static String formatAmount(int amount) {
        return NumberFormat.getIntegerInstance(Locale.GERMANY).format(amount);
    }

    public static Component formatDisplay(String format, int amount, String itemName, boolean smallCaps) {
        String formattedAmount = formatAmount(amount);
        String nameValue = smallCaps ? SmallCapsUtil.toSmallCaps(itemName) : itemName;
        String raw = format != null ? format : "<gold><bold>{amount}x</bold></gold> <white>{item}</white>";
        if (smallCaps) {
            return Text.line(raw, Map.of("amount", formattedAmount, "item", nameValue));
        }
        String replaced = raw
                .replace("{amount}", Text.escape(formattedAmount))
                .replace("{item}", Text.escape(nameValue));
        return Text.noItalic(MM.deserialize(replaced));
    }

    private static long packCell(int x, int z) {
        return (((long) x) << 32) ^ (z & 0xffffffffL);
    }
}
