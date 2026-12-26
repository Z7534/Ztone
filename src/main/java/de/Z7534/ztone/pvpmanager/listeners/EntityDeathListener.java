package de.Z7534.ztone.pvpmanager.listeners;

import de.Z7534.ztone.pvpmanager.Pvpmanager;
import de.Z7534.ztone.stonelog.util.MaterialNameUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EntityDeathListener implements Listener {

    private static final int MAX_WEAPON_NAME_LENGTH = 64;

    private final Pvpmanager plugin;
    private final Set<UUID> pendingRespawnCommands = ConcurrentHashMap.newKeySet();

    public EntityDeathListener(Pvpmanager plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        boolean isCombatLogDeath = victim.hasMetadata("combatlog_punishment") &&
                !victim.getMetadata("combatlog_punishment").isEmpty() &&
                victim.getMetadata("combatlog_punishment").get(0).value() instanceof Boolean &&
                (Boolean) victim.getMetadata("combatlog_punishment").get(0).value();

        plugin.getCombatManager().untag(victim);
        plugin.getCombatManager().onOpponentDeath(victim.getUniqueId());

        boolean isPvpKill = killer != null && !killer.equals(victim);
        boolean deathchestActive = plugin.getPlugin().getConfigManager().isDeathchestEnabled()
                && (plugin.getPlugin().getDeathchest() == null
                || plugin.getPlugin().getDeathchest().isEnabledInWorld(victim.getWorld()));

        if (isPvpKill) {
            if (!deathchestActive) {
                handleProtectedDrops(event, killer, victim);
            }
        } else {
            if (!deathchestActive) {
                applyDropMode(event);
            }
        }

        if (isCombatLogDeath) {
            event.setDeathMessage(null);
        }

        if (!isPvpKill) {
            return;
        }

        boolean excluded = plugin.getConfigManager().config()
                .getStringList("Player Kills.WorldGuard Exclusions").contains(victim.getWorld().getName());

        if (!excluded) {
            if (!plugin.getConfigManager().config().getStringList("Player Kills.Commands On Kill.Commands").isEmpty()) {
                event.deathMessage(null);
            }
            handleRewardsAndPenalties(killer, victim);
            handleCommandsOnKill(killer, victim, event);
            handleDeathEffects(victim);
        }

        if (!plugin.getConfigManager().config().getStringList("Player Kills.Commands On Respawn").isEmpty()) {
            pendingRespawnCommands.add(victim.getUniqueId());
        }

        plugin.getAntiKillAbuseManager().registerKillAndCheckAbuse(killer, victim);

        if (isCombatLogDeath) {
            victim.removeMetadata("combatlog_punishment", plugin.getPlugin());
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (!pendingRespawnCommands.remove(player.getUniqueId())) {
            return;
        }
        List<String> commands = plugin.getConfigManager().config().getStringList("Player Kills.Commands On Respawn");
        if (commands.isEmpty()) {
            return;
        }
        String playerName = player.getName();
        Bukkit.getScheduler().runTask(plugin.getPlugin(), () -> {
            for (String command : commands) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("{player}", playerName));
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingRespawnCommands.remove(event.getPlayer().getUniqueId());
    }

    private void handleProtectedDrops(PlayerDeathEvent event, Player killer, Player victim) {
        long protectSeconds = plugin.getConfigManager().config().getLong("Player Kills.Loot Protection.Time",
                plugin.getConfigManager().config().getLong("Loot Protection.Time", 0));
        boolean lootProtectionEnabled = plugin.getConfigManager().config().getBoolean("Player Kills.Loot Protection.Enabled",
                plugin.getConfigManager().config().getBoolean("Loot Protection.Enabled", false));

        if (!lootProtectionEnabled || protectSeconds <= 0 || victim.getLocation().getWorld() == null) {
            applyDropMode(event);
            return;
        }

        List<ItemStack> drops = new ArrayList<>(event.getDrops());
        event.getDrops().clear();

        for (ItemStack item : drops) {
            if (item != null && !item.getType().isAir()) {
                Item droppedItem = victim.getWorld().dropItemNaturally(victim.getLocation(), item);
                plugin.getLootProtectionManager().registerItem(droppedItem, killer.getUniqueId(), protectSeconds);
            }
        }

        int droppedExp = event.getDroppedExp();
        if (droppedExp > 0) {
            ExperienceOrb orb = victim.getWorld().spawn(victim.getLocation(), ExperienceOrb.class);
            orb.setExperience(droppedExp);
            plugin.getLootProtectionManager().registerOrb(orb, killer.getUniqueId(), protectSeconds);
            event.setDroppedExp(0);
        }

        plugin.getMessageDispatcher().send(killer, "Loot_Protection_Winner_Notice",
                Map.of("time", String.valueOf(protectSeconds), "victim", victim.getName()));
    }

    private void applyDropMode(PlayerDeathEvent event) {
        String mode = plugin.getConfigManager().config().getString("Other Settings.Player Drop Mode", "ALWAYS");
        Player killer = event.getEntity().getKiller();
        switch (mode.toUpperCase()) {
            case "KEEP" -> {
                event.getDrops().clear();
                event.setKeepInventory(true);
                event.setDroppedExp(0);
            }
            case "CLEAR" -> {
                event.getDrops().clear();
                event.setDroppedExp(0);
            }
            case "TRANSFER" -> {
                if (killer != null) {
                    List<ItemStack> drops = new ArrayList<>(event.getDrops());
                    event.getDrops().clear();
                    for (ItemStack item : drops) {
                        Map<Integer, ItemStack> overflow = killer.getInventory().addItem(item);
                        overflow.values().forEach(remaining -> killer.getWorld().dropItemNaturally(killer.getLocation(), remaining));
                    }
                }
            }
            case "DROP", "ALWAYS" -> {
            }
            default -> {
            }
        }
    }

    private void handleRewardsAndPenalties(Player killer, Player victim) {
        double expSteal = plugin.getConfigManager().config().getDouble("Player Kills.Exp Steal", 0);
        if (expSteal > 0) {
            int stolen = (int) (victim.getTotalExperience() * expSteal);
            if (stolen > 0) {
                killer.giveExp(stolen);
                plugin.getMessageDispatcher().send(killer, "Exp_Won", Map.of("victim", victim.getName(), "exp", String.valueOf(stolen)));
                plugin.getMessageDispatcher().send(victim, "Exp_Stolen", Map.of("player", killer.getName(), "exp", String.valueOf(stolen)));
            }
        }
    }

    private static final LegacyComponentSerializer LEGACY_AMPERSAND_HEX = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    private void handleCommandsOnKill(Player killer, Player victim, PlayerDeathEvent event) {
        String itemName = resolveWeaponDisplayName(killer.getInventory().getItemInMainHand());
        for (String command : plugin.getConfigManager().config().getStringList("Player Kills.Commands On Kill.Commands")) {
            String parsed = command.replace("{player}", killer.getName())
                    .replace("{victim}", victim.getName())
                    .replace("{item}", itemName);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }
    }

    public static String resolveWeaponDisplayName(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return ensureResetSuffix("Faust");
        }
        String fallback = MaterialNameUtil.prettify(item.getType());
        if (item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                Component nameComponent = null;
                if (meta.hasDisplayName()) {
                    nameComponent = meta.displayName();
                } else if (meta.hasItemName()) {
                    nameComponent = meta.itemName();
                }
                if (nameComponent != null) {
                    return formatWeaponComponent(nameComponent, fallback);
                }
            }
        }
        return ensureResetSuffix(fallback);
    }

    public static String formatWeaponComponent(Component component, String fallbackName) {
        if (component != null) {
            String serialized = sanitizeWeaponName(LEGACY_AMPERSAND_HEX.serialize(component));
            if (!serialized.isEmpty()) {
                return ensureResetSuffix(serialized);
            }
        }
        String fallback = fallbackName != null && !fallbackName.isBlank() ? sanitizeWeaponName(fallbackName) : "Faust";
        return ensureResetSuffix(fallback.isEmpty() ? "Faust" : fallback);
    }

    public static String sanitizeWeaponName(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        // Strip control characters (newlines, tabs, NUL, etc.), MiniMessage tag brackets (<, >) and @ selectors
        String cleaned = raw.replaceAll("\\p{Cntrl}", "")
                .replace("<", "")
                .replace(">", "")
                .replace("@", "")
                .trim();
        if (cleaned.length() > MAX_WEAPON_NAME_LENGTH) {
            cleaned = cleaned.substring(0, MAX_WEAPON_NAME_LENGTH);
            // Avoid dangling '&' or '§' color prefix at truncation boundary
            while (cleaned.endsWith("&") || cleaned.endsWith("§")) {
                cleaned = cleaned.substring(0, cleaned.length() - 1);
            }
            cleaned = cleaned.trim();
        }
        return cleaned;
    }

    public static String ensureResetSuffix(String name) {
        if (name == null || name.isBlank()) {
            return "Faust&r";
        }
        if (name.endsWith("&r") || name.endsWith("&R") || name.endsWith("§r") || name.endsWith("§R")) {
            return name;
        }
        return name + "&r";
    }

    private void handleDeathEffects(Player victim) {
        if (plugin.getConfigManager().config().getBoolean("Player Kills.Death Effects.Lightning", false)) {
            victim.getWorld().strikeLightningEffect(victim.getLocation());
        }
    }
}
