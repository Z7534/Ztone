package de.Z7534.ztone.claims.gui;

import de.Z7534.ztone.claims.ClaimsContext;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.ClaimLogEntry;
import de.Z7534.ztone.claims.util.GuiUtil;
import de.Z7534.ztone.claims.util.ItemBuilder;
import de.Z7534.ztone.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ClaimLogGui extends Gui {

    public enum Filter {
        ALL("Alle Einträge", List.of()),
        TRUST("Trust & Rechte", List.of(
                "TRUST_ADD", "TRUST_REMOVE", "TRUST_PERMS",
                "MANAGER_ADD", "MANAGER_REMOVE",
                "CLAN_TRUST", "ALLY_TRUST", "VISITOR_PERMS"
        )),
        BAN("Bans", List.of("BAN_ADD", "BAN_REMOVE", "BAN_ALL")),
        CLAIM("Claim-Aktionen", List.of(
                "CLAIM", "UNCLAIM", "ADMIN_UNCLAIM", "DELETE",
                "TRANSFER", "INACTIVITY_TRANSFER", "MERGE", "RENAME",
                "INACTIVITY_RESTORE", "INACTIVITY_RIGHTS_SYNC"
        ));

        private final String displayName;
        private final List<String> actions;

        Filter(String displayName, List<String> actions) {
            this.displayName = displayName;
            this.actions = actions;
        }

        public String displayName() {
            return displayName;
        }

        public List<String> actions() {
            return actions;
        }

        public static Filter next(Filter current) {
            Filter[] values = values();
            if (current == null) {
                return values[0];
            }
            return values[(current.ordinal() + 1) % values.length];
        }
    }

    public enum BackTarget {
        SETTINGS, TRUST, BAN
    }

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private static final int PER_PAGE = 45;
    private static final int SLOT_BACK = 45;
    private static final int SLOT_PREV = 47;
    private static final int SLOT_FILTER = 49;
    private static final int SLOT_NEXT = 51;
    private static final int SLOT_INFO = 53;

    private final ClaimsContext ctx;
    private final Claim claim;
    private final Filter filter;
    private final BackTarget backTarget;
    private final List<ClaimLogEntry> entries;
    private final int page;
    private final int pages;

    public static void openAsync(ClaimsContext ctx, Player player, Claim claim,
                                 Filter filter, BackTarget backTarget, int page) {
        final long claimId = claim.id();
        final Filter actualFilter = filter != null ? filter : Filter.ALL;
        Bukkit.getScheduler().runTaskAsynchronously(ctx.plugin(), () -> {
            List<ClaimLogEntry> logs = ctx.claims().getLogsForClaim(claimId, actualFilter.actions(), 180);
            Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                if (!player.isOnline()) return;
                Claim current = ctx.claims().getOwned(player.getUniqueId(), claimId);
                if (current == null) {
                    player.closeInventory();
                    return;
                }
                new ClaimLogGui(ctx, current, actualFilter, backTarget, logs, page).open(player);
            });
        });
    }

    public ClaimLogGui(ClaimsContext ctx, Claim claim, Filter filter, BackTarget backTarget,
                       List<ClaimLogEntry> entries, int page) {
        super(54, Text.line("<gold>Verlauf - " + Text.escape(claim.name())));
        this.ctx = ctx;
        this.claim = claim;
        this.filter = filter != null ? filter : Filter.ALL;
        this.backTarget = backTarget != null ? backTarget : BackTarget.SETTINGS;
        this.entries = entries != null ? entries : List.of();
        this.page = GuiUtil.clampPage(page, this.entries.size(), PER_PAGE);
        this.pages = GuiUtil.pageCount(this.entries.size(), PER_PAGE);
        build();
    }

    private void build() {
        if (entries.isEmpty()) {
            inventory.setItem(22, ItemBuilder.of(Material.PAPER)
                    .name(Text.line("<gray>Keine Verlaufseinträge gefunden"))
                    .lore(
                            Text.line("<dark_gray>Filter: <yellow>" + filter.displayName()),
                            Text.line("<gray>Sobald Änderungen erfolgen, erscheinen sie hier.")
                    )
                    .build());
        } else {
            int from = page * PER_PAGE;
            int to = Math.min(entries.size(), from + PER_PAGE);
            int slot = 0;
            for (ClaimLogEntry entry : entries.subList(from, to)) {
                inventory.setItem(slot++, buildEntryItem(entry));
            }
        }

        inventory.setItem(SLOT_BACK, GuiUtil.backButton(ctx.config().itemModel("trust-back")));
        if (page > 0) {
            inventory.setItem(SLOT_PREV, GuiUtil.prevPageButton(page + 1, pages, ctx.config().itemModel("page-prev")));
        }
        if (page < pages - 1) {
            inventory.setItem(SLOT_NEXT, GuiUtil.nextPageButton(page + 1, pages, ctx.config().itemModel("page-next")));
        }

        List<Component> filterLore = new ArrayList<>();
        for (Filter f : Filter.values()) {
            if (f == filter) {
                filterLore.add(Text.line("<green>» <bold>" + f.displayName() + "</bold>"));
            } else {
                filterLore.add(Text.line("<gray>  " + f.displayName()));
            }
        }
        filterLore.add(Component.empty());
        filterLore.add(Text.line("<yellow>Linksklick: <white>Filter wechseln"));

        inventory.setItem(SLOT_FILTER, ItemBuilder.of(Material.HOPPER)
                .name(Text.line("<gold>Filter: <yellow>" + filter.displayName()))
                .lore(filterLore)
                .build());

        inventory.setItem(SLOT_INFO, ItemBuilder.of(Material.BOOK)
                .name(Text.line("<yellow>Verlauf-Übersicht"))
                .lore(
                        Text.line("<gray>Claim: <white>" + Text.escape(claim.name())),
                        Text.line("<gray>Filter: <yellow>" + filter.displayName()),
                        Text.line("<gray>Einträge: <white>" + entries.size()),
                        Text.line("<gray>Seite: <white>" + (page + 1) + "/" + pages)
                )
                .build());
    }

    private org.bukkit.inventory.ItemStack buildEntryItem(ClaimLogEntry entry) {
        String action = entry.action() != null ? entry.action().toUpperCase(Locale.ROOT) : "INFO";
        Material icon = iconFor(action);
        String title = titleFor(action);
        String timeStr = DATE_FORMAT.format(Instant.ofEpochMilli(entry.timestamp()));

        List<Component> lore = new ArrayList<>();
        lore.add(Text.line("<gray>Zeit: <white>" + timeStr));
        lore.add(Text.line("<gray>Von: <yellow>" + Text.escape(entry.playerName() != null ? entry.playerName() : "Unbekannt")));
        if (entry.details() != null && !entry.details().isBlank()) {
            lore.add(Component.empty());
            for (String line : wrapLines(entry.details(), 44)) {
                lore.add(Text.line("<gray>" + Text.escape(line)));
            }
        }

        return ItemBuilder.of(icon)
                .name(Text.line(title))
                .lore(lore)
                .build();
    }

    private static Material iconFor(String action) {
        return switch (action) {
            case "TRUST_ADD" -> Material.LIME_DYE;
            case "TRUST_REMOVE" -> Material.RED_DYE;
            case "TRUST_PERMS" -> Material.COMPARATOR;
            case "MANAGER_ADD", "MANAGER_REMOVE" -> Material.NETHER_STAR;
            case "CLAN_TRUST" -> Material.EMERALD_BLOCK;
            case "ALLY_TRUST" -> Material.DIAMOND_BLOCK;
            case "VISITOR_PERMS" -> Material.OAK_FENCE_GATE;
            case "BAN_ADD" -> Material.BARRIER;
            case "BAN_REMOVE" -> Material.SHIELD;
            case "BAN_ALL" -> Material.REDSTONE_BLOCK;
            case "RENAME" -> Material.NAME_TAG;
            case "TRANSFER", "INACTIVITY_TRANSFER" -> Material.ENDER_PEARL;
            case "MERGE" -> Material.SLIME_BALL;
            case "UNCLAIM", "ADMIN_UNCLAIM", "DELETE" -> Material.TNT;
            default -> Material.PAPER;
        };
    }

    private static String titleFor(String action) {
        return switch (action) {
            case "TRUST_ADD" -> "<green><bold>Trust hinzugefügt</bold>";
            case "TRUST_REMOVE" -> "<red><bold>Trust entzogen</bold>";
            case "TRUST_PERMS" -> "<aqua><bold>Trust-Rechte geändert</bold>";
            case "MANAGER_ADD" -> "<gold><bold>Truster (Co-Owner) ernannt</bold>";
            case "MANAGER_REMOVE" -> "<yellow><bold>Truster (Co-Owner) entfernt</bold>";
            case "CLAN_TRUST" -> "<green><bold>Clan-Trust</bold>";
            case "ALLY_TRUST" -> "<aqua><bold>Allianz-Trust</bold>";
            case "VISITOR_PERMS" -> "<yellow><bold>Besucher-Rechte</bold>";
            case "BAN_ADD" -> "<dark_red><bold>Spieler gebannt</bold>";
            case "BAN_REMOVE" -> "<green><bold>Spieler entbannt</bold>";
            case "BAN_ALL" -> "<red><bold>Alle Fremden (Ban-All)</bold>";
            case "RENAME" -> "<yellow><bold>Umbenannt</bold>";
            case "CLAIM" -> "<green><bold>Claim erstellt / erweitert</bold>";
            case "UNCLAIM" -> "<red><bold>Unclaim</bold>";
            case "ADMIN_UNCLAIM" -> "<dark_red><bold>Admin-Unclaim</bold>";
            case "DELETE" -> "<dark_red><bold>Claim gelöscht</bold>";
            case "TRANSFER" -> "<aqua><bold>Claim übertragen</bold>";
            case "INACTIVITY_TRANSFER" -> "<gold><bold>HIGHTEAM-Übernahme</bold>";
            case "MERGE" -> "<light_purple><bold>Claims zusammengeführt</bold>";
            default -> "<yellow><bold>" + Text.escape(action) + "</bold>";
        };
    }

    public static List<String> wrapLines(String text, int maxLen) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return out;
        }
        String remaining = text.trim();
        while (remaining.length() > maxLen) {
            int split = remaining.lastIndexOf(' ', maxLen);
            if (split <= 0) {
                split = maxLen;
            }
            out.add(remaining.substring(0, split).trim());
            remaining = remaining.substring(split).trim();
        }
        if (!remaining.isEmpty()) {
            out.add(remaining);
        }
        return out;
    }

    @Override
    public void onClick(Player player, int slot, ClickType clickType) {
        Claim current = ctx.claims().getOwned(player.getUniqueId(), claim.id());
        if (current == null) {
            player.closeInventory();
            return;
        }
        if (slot == SLOT_BACK) {
            switch (backTarget) {
                case TRUST -> new TrustGui(ctx, current).open(player);
                case BAN -> new BanGui(ctx, current).open(player);
                case SETTINGS -> new ClaimSettingsGui(ctx, current).open(player);
            }
            return;
        }
        if (slot == SLOT_PREV && page > 0) {
            new ClaimLogGui(ctx, current, filter, backTarget, entries, page - 1).open(player);
            return;
        }
        if (slot == SLOT_NEXT && page < pages - 1) {
            new ClaimLogGui(ctx, current, filter, backTarget, entries, page + 1).open(player);
            return;
        }
        if (slot == SLOT_FILTER) {
            Filter next = Filter.next(filter);
            openAsync(ctx, player, current, next, backTarget, 0);
        }
    }
}
