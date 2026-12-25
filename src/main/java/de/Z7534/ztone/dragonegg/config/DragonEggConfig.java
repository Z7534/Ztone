package de.Z7534.ztone.dragonegg.config;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.util.ConfigUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

public class DragonEggConfig {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    public record EggMetaInfo(@Nullable String owner, @Nullable String date) {}

    public record EggMatcherSnapshot(boolean matchAny, @Nullable Pattern namePattern, List<Pattern> lorePatterns) {}

    private final Ztone plugin;
    private final NamespacedKey securedEggKey;
    private final NamespacedKey eggOwnerKey;
    private final NamespacedKey eggDateKey;
    private File configFile;
    private FileConfiguration config;

    private boolean matchAnyEgg;
    private boolean permanentPvp;
    private boolean allowClaimEntry;
    private boolean blockContainers;
    private boolean questEnabled;
    private int questCycleDays;
    private int questOfflineMaxDays;
    private int questPlaytimeHours;
    private int questBlocksBroken;
    private int questMobsKilled;

    private boolean fixedLore;
    private String securedName;
    private List<String> securedLore;
    private String securedDateFormat;
    private DateTimeFormatter dateFormatter;

    private String prefix;
    private Pattern nameMatcherPattern;
    private List<Pattern> loreMatcherPatterns;

    public DragonEggConfig(Ztone plugin) {
        this.plugin = plugin;
        this.securedEggKey = new NamespacedKey(plugin, "secured_dragon_egg");
        this.eggOwnerKey = new NamespacedKey(plugin, "dragon_egg_owner");
        this.eggDateKey = new NamespacedKey(plugin, "dragon_egg_date");
        this.configFile = new File(plugin.getDataFolder(), "dragonegg/config.yml");
    }

    public void load() {
        this.config = ConfigUtil.loadAndSync(plugin, configFile, "dragonegg/config.yml");

        this.matchAnyEgg = config.getBoolean("match-any-egg", false);
        this.permanentPvp = config.getBoolean("permanent-pvp", true);
        // Drachenei-Träger dürfen Claims uneingeschränkt betreten (keine Claim-Restriktionen).
        this.allowClaimEntry = true;
        this.blockContainers = config.getBoolean("block-containers", true);
        this.questEnabled = config.getBoolean("quest.enabled", true);
        this.questCycleDays = Math.max(1, config.getInt("quest.cycle-days", 7));
        this.questOfflineMaxDays = Math.max(1, config.getInt("quest.offline-max-days", 7));
        this.questPlaytimeHours = Math.max(1, config.getInt("quest.playtime-hours", 8));
        this.questBlocksBroken = Math.max(1, config.getInt("quest.blocks-broken", 1500));
        this.questMobsKilled = Math.max(1, config.getInt("quest.mobs-killed", 150));

        this.fixedLore = config.getBoolean("egg.secured.fixed-lore", true);
        this.securedName = config.getString("egg.secured.name", "<light_purple><bold>Drachenei</bold></light_purple>");
        this.securedLore = config.getStringList("egg.secured.lore");
        if (securedLore == null || securedLore.isEmpty()) {
            securedLore = List.of(
                    "<gray>Gesichert von <yellow><player></yellow></gray>",
                    "<gray>Datum: <white><date></white></gray>"
            );
        }
        this.securedDateFormat = config.getString("egg.secured.date-format", "dd.MM.yyyy");
        try {
            this.dateFormatter = DateTimeFormatter.ofPattern(securedDateFormat);
        } catch (Exception e) {
            this.dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        }

        this.prefix = config.getString("messages.prefix",
                "<gradient:#DDA0DD:#BA55D3><bold>DRAGONEGG</bold></gradient> <dark_gray>»</dark_gray>");

        buildMatcherPatterns();
    }

    private void buildMatcherPatterns() {
        if (securedName != null && !securedName.isBlank() && !"*".equals(securedName.trim())) {
            String plainName = MM.stripTags(securedName);
            String regex = replacePlaceholdersRegex(plainName);
            this.nameMatcherPattern = Pattern.compile("^\\s*" + regex + "\\s*$", Pattern.CASE_INSENSITIVE);
        } else {
            this.nameMatcherPattern = null;
        }

        this.loreMatcherPatterns = new ArrayList<>();
        if (securedLore != null) {
            for (String rawLine : securedLore) {
                if (rawLine == null || rawLine.isBlank()) continue;
                String plainLine = MM.stripTags(rawLine);
                String regex = replacePlaceholdersRegex(plainLine);
                loreMatcherPatterns.add(Pattern.compile(".*" + regex + ".*", Pattern.CASE_INSENSITIVE));
            }
        }
    }

    private String replacePlaceholdersRegex(String text) {
        String quoted = Pattern.quote(text);
        quoted = quoted.replace("<player>", "\\E.+?\\Q")
                .replace("{player}", "\\E.+?\\Q")
                .replace("%player%", "\\E.+?\\Q")
                .replace("<date>", "\\E.+?\\Q")
                .replace("{date}", "\\E.+?\\Q")
                .replace("%date%", "\\E.+?\\Q");
        return quoted;
    }

    private Component itemText(String miniMessageTemplate, TagResolver placeholders) {
        if (miniMessageTemplate == null || miniMessageTemplate.isBlank()) {
            return Component.empty();
        }
        String normalized = normalizePlaceholders(miniMessageTemplate);
        return MM.deserialize(normalized, placeholders).decoration(TextDecoration.ITALIC, false);
    }

    public static String normalizePlaceholders(String template) {
        if (template == null) return "";
        return template.replace("{player}", "<player>")
                .replace("%player%", "<player>")
                .replace("{date}", "<date>")
                .replace("%date%", "<date>");
    }

    public EggMatcherSnapshot createMatcherSnapshot() {
        return new EggMatcherSnapshot(
                matchAnyEgg,
                nameMatcherPattern,
                loreMatcherPatterns != null ? List.copyOf(loreMatcherPatterns) : List.of()
        );
    }

    public boolean hasSecuredTag(ItemStack item) {
        if (item == null || item.getType() != Material.DRAGON_EGG || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        Byte flag = meta.getPersistentDataContainer().get(securedEggKey, PersistentDataType.BYTE);
        return flag != null && flag == (byte) 1;
    }

    public @Nullable EggMetaInfo extractEggMetaInfo(ItemStack item) {
        if (item == null || item.getType() != Material.DRAGON_EGG || !item.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String owner = pdc.get(eggOwnerKey, PersistentDataType.STRING);
        String date = pdc.get(eggDateKey, PersistentDataType.STRING);
        if (owner == null && date == null) {
            return null;
        }
        return new EggMetaInfo(owner, date);
    }

    public void tagEntityAsSecuredEgg(Entity entity, @Nullable String owner, @Nullable String date) {
        if (entity == null) return;
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(securedEggKey, PersistentDataType.BYTE, (byte) 1);
        if (owner != null && !owner.isBlank()) {
            pdc.set(eggOwnerKey, PersistentDataType.STRING, owner);
        }
        if (date != null && !date.isBlank()) {
            pdc.set(eggDateKey, PersistentDataType.STRING, date);
        }
    }

    public boolean isEntitySecuredEgg(Entity entity) {
        if (entity == null) return false;
        Byte flag = entity.getPersistentDataContainer().get(securedEggKey, PersistentDataType.BYTE);
        return flag != null && flag == (byte) 1;
    }

    public @Nullable EggMetaInfo extractEntityEggMetaInfo(Entity entity) {
        if (entity == null) return null;
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        String owner = pdc.get(eggOwnerKey, PersistentDataType.STRING);
        String date = pdc.get(eggDateKey, PersistentDataType.STRING);
        if (owner == null && date == null) {
            return null;
        }
        return new EggMetaInfo(owner, date);
    }

    public ItemStack createSecuredEgg(Player winner) {
        String playerName = winner != null ? winner.getName() : "Unbekannt";
        String dateStr = LocalDate.now().format(dateFormatter);
        ItemStack item = ItemStack.of(Material.DRAGON_EGG);
        applyConfiguredMeta(item, playerName, dateStr);
        return item;
    }

    /**
     * Wendet den aktuell konfigurierten Namen, die feste Lore und das PDC-Tag auf ein Drachenei an.
     * Gibt true zurück, wenn sich das ItemMeta tatsächlich geändert hat.
     */
    public boolean applyConfiguredMeta(ItemStack item, @Nullable String fallbackOwner, @Nullable String fallbackDate) {
        if (item == null || item.getType() != Material.DRAGON_EGG) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String storedOwner = pdc.get(eggOwnerKey, PersistentDataType.STRING);
        String storedDate = pdc.get(eggDateKey, PersistentDataType.STRING);

        String resolvedOwner = (storedOwner != null && !storedOwner.isBlank())
                ? storedOwner
                : ((fallbackOwner != null && !fallbackOwner.isBlank()) ? fallbackOwner : "Unbekannt");
        String resolvedDate = (storedDate != null && !storedDate.isBlank())
                ? storedDate
                : ((fallbackDate != null && !fallbackDate.isBlank()) ? fallbackDate : LocalDate.now().format(dateFormatter));

        TagResolver placeholders = TagResolver.resolver(
                Placeholder.unparsed("player", resolvedOwner),
                Placeholder.unparsed("date", resolvedDate)
        );

        boolean applyName = securedName != null && !securedName.isBlank() && !"*".equals(securedName.trim());
        Component desiredName = applyName ? itemText(securedName, placeholders) : null;
        List<Component> desiredLore = (securedLore != null && !securedLore.isEmpty())
                ? securedLore.stream().map(line -> itemText(line, placeholders)).toList()
                : List.of();

        Byte existingFlag = pdc.get(securedEggKey, PersistentDataType.BYTE);
        boolean pdcMatches = existingFlag != null && existingFlag == (byte) 1
                && Objects.equals(storedOwner, resolvedOwner)
                && Objects.equals(storedDate, resolvedDate);

        boolean nameMatches = !applyName || Objects.equals(meta.customName(), desiredName);
        List<Component> currentLore = meta.lore();
        boolean loreMatches = desiredLore.isEmpty()
                ? (currentLore == null || currentLore.isEmpty())
                : Objects.equals(currentLore, desiredLore);

        if (pdcMatches && nameMatches && loreMatches) {
            return false;
        }

        pdc.set(securedEggKey, PersistentDataType.BYTE, (byte) 1);
        pdc.set(eggOwnerKey, PersistentDataType.STRING, resolvedOwner);
        pdc.set(eggDateKey, PersistentDataType.STRING, resolvedDate);

        if (applyName) {
            meta.customName(desiredName);
            meta.displayName(desiredName);
        }
        meta.lore(desiredLore.isEmpty() ? null : desiredLore);

        item.setItemMeta(meta);
        return true;
    }

    public boolean isSecuredEgg(ItemStack item) {
        return matchesSecuredEgg(item, matchAnyEgg, nameMatcherPattern, loreMatcherPatterns);
    }

    public boolean matchesSnapshot(ItemStack item, @Nullable EggMatcherSnapshot snapshot) {
        if (snapshot == null) {
            return isSecuredEgg(item);
        }
        return matchesSecuredEgg(item, snapshot.matchAny(), snapshot.namePattern(), snapshot.lorePatterns());
    }

    private boolean matchesSecuredEgg(ItemStack item, boolean matchAny,
                                      @Nullable Pattern namePattern, @Nullable List<Pattern> lorePatterns) {
        if (item == null || item.getType() != Material.DRAGON_EGG) {
            return false;
        }

        if (matchAny || hasSecuredTag(item)) {
            return true;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return namePattern == null && (lorePatterns == null || lorePatterns.isEmpty());
        }

        if (namePattern != null) {
            String plainName = extractPlainName(meta);
            if (plainName == null || !namePattern.matcher(plainName.trim()).matches()) {
                return false;
            }
        }

        if (lorePatterns != null && !lorePatterns.isEmpty()) {
            List<String> plainLore = extractPlainLore(meta);
            if (plainLore.isEmpty()) {
                return false;
            }
            for (Pattern pattern : lorePatterns) {
                boolean matched = false;
                for (String line : plainLore) {
                    if (pattern.matcher(line).matches()) {
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    return false;
                }
            }
        }

        return true;
    }

    private String extractPlainName(ItemMeta meta) {
        if (meta == null) return null;
        try {
            if (meta.hasCustomName() && meta.customName() != null) {
                return PLAIN.serialize(meta.customName());
            }
        } catch (Throwable ignored) {}
        try {
            if (meta.hasDisplayName() && meta.displayName() != null) {
                return PLAIN.serialize(meta.displayName());
            }
        } catch (Throwable ignored) {}
        try {
            if (meta.hasItemName() && meta.itemName() != null) {
                return PLAIN.serialize(meta.itemName());
            }
        } catch (Throwable ignored) {}
        try {
            if (meta.getDisplayName() != null && !meta.getDisplayName().isEmpty()) {
                return ChatColor.stripColor(meta.getDisplayName());
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private List<String> extractPlainLore(ItemMeta meta) {
        if (meta == null) return List.of();
        List<String> result = new ArrayList<>();
        try {
            if (meta.hasLore()) {
                List<Component> compLore = meta.lore();
                if (compLore != null && !compLore.isEmpty()) {
                    for (Component comp : compLore) {
                        result.add(PLAIN.serialize(comp));
                    }
                    return result;
                }
                List<String> strLore = meta.getLore();
                if (strLore != null && !strLore.isEmpty()) {
                    for (String line : strLore) {
                        result.add(ChatColor.stripColor(line));
                    }
                    return result;
                }
            }
        } catch (Throwable ignored) {}
        return result;
    }

    public Component getMessage(String key, Map<String, String> placeholders) {
        String template = config.getString("messages." + key, "<prefix> <red>Fehlende Nachricht: " + key + "</red>");
        template = template.replace("<prefix>", prefix);
        return de.Z7534.ztone.util.Text.line(template, placeholders);
    }

    public Component getMessage(String key) {
        return getMessage(key, Map.of());
    }

    public String getRawMessage(String key, String def) {
        return config.getString("messages." + key, def);
    }

    public boolean isMatchAnyEgg() { return matchAnyEgg; }
    public boolean isPermanentPvp() { return permanentPvp; }
    public boolean isAllowClaimEntry() { return allowClaimEntry; }
    public boolean isBlockContainers() { return blockContainers; }
    public boolean isQuestEnabled() { return questEnabled; }
    public int getQuestCycleDays() { return questCycleDays; }
    public int getQuestOfflineMaxDays() { return questOfflineMaxDays; }
    public int getQuestPlaytimeHours() { return questPlaytimeHours; }
    public int getQuestBlocksBroken() { return questBlocksBroken; }
    public int getQuestMobsKilled() { return questMobsKilled; }
    public boolean isFixedLore() { return fixedLore; }
    public String getSecuredName() { return securedName; }
    public List<String> getSecuredLore() { return securedLore; }
    public String getSecuredDateFormat() { return securedDateFormat; }
    public DateTimeFormatter getDateFormatter() { return dateFormatter; }
    public String getPrefix() { return prefix; }
}
