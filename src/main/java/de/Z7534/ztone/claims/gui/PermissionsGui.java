package de.Z7534.ztone.claims.gui;

import de.Z7534.ztone.claims.ClaimsContext;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.ClaimPermission;
import de.Z7534.ztone.claims.model.TrustedPlayer;
import de.Z7534.ztone.claims.util.GuiUtil;
import de.Z7534.ztone.claims.util.ItemBuilder;
import de.Z7534.ztone.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.UUID;

public final class PermissionsGui extends Gui {

    public enum TargetType {
        PLAYER, VISITOR, CLAN, ALLY
    }

    private static final Material[] ICONS = {
            Material.DIAMOND_PICKAXE, Material.WATER_BUCKET, Material.CHEST, Material.OAK_DOOR,
            Material.LEVER, Material.HOPPER, Material.IRON_SWORD, Material.DIAMOND_SWORD,
            Material.SADDLE, Material.ITEM_FRAME, Material.FLINT_AND_STEEL, Material.BELL,
            Material.SPAWNER, Material.OAK_STAIRS
    };

    private static final int SLOT_BACK = 18;
    private static final int SLOT_GROUP_TOGGLE = 20;
    private static final int SLOT_ALLOW_ALL = 22;
    private static final int SLOT_DENY_ALL = 26;

    private final ClaimsContext ctx;
    private final Claim claim;
    private final TargetType targetType;
    private final UUID target;

    public PermissionsGui(ClaimsContext ctx, Claim claim, UUID target) {
        this(ctx, claim, target == null ? TargetType.VISITOR : TargetType.PLAYER, target);
    }

    public PermissionsGui(ClaimsContext ctx, Claim claim, TargetType targetType, UUID target) {
        super(27, buildTitle(targetType, target));
        this.ctx = ctx;
        this.claim = claim;
        this.targetType = targetType != null ? targetType : (target == null ? TargetType.VISITOR : TargetType.PLAYER);
        this.target = target;
        build();
    }

    private static Component buildTitle(TargetType type, UUID target) {
        TargetType resolved = type != null ? type : (target == null ? TargetType.VISITOR : TargetType.PLAYER);
        return switch (resolved) {
            case VISITOR -> Text.line("<dark_green>Rechte - Besucher");
            case CLAN -> Text.line("<dark_green>Rechte - Clan-Trust");
            case ALLY -> Text.line("<dark_green>Rechte - Allianz-Trust");
            case PLAYER -> {
                String name = target != null ? Bukkit.getOfflinePlayer(target).getName() : null;
                yield Text.line("<dark_green>Rechte" + (name != null ? " - " + Text.escape(name) : ""));
            }
        };
    }

    private int currentMask() {
        return currentMaskOf(claim);
    }

    private void build() {
        int mask = currentMask();
        ClaimPermission[] perms = ClaimPermission.values();
        for (int i = 0; i < perms.length; i++) {
            ClaimPermission perm = perms[i];
            boolean enabled = ClaimPermission.has(mask, perm);
            String key = "permissions-right-" + perm.name().toLowerCase();
            inventory.setItem(i, ItemBuilder.of(ICONS[i])
                    .name(Text.line((enabled ? "<green>" : "<red>") + perm.description() + GuiUtil.toggleSuffix(enabled)))
                    .lore(Text.line("<gray>Linksklick, umschalten."))
                    .model(ctx.config().itemModel(key))
                    .glow(enabled)
                    .build());
        }

        inventory.setItem(SLOT_BACK, GuiUtil.backButton(ctx.config().itemModel("permissions-back")));

        if (targetType == TargetType.CLAN) {
            boolean active = claim.isClanTrustEnabled();
            inventory.setItem(SLOT_GROUP_TOGGLE, ItemBuilder.of(active ? Material.EMERALD_BLOCK : Material.GRAY_CONCRETE)
                    .name(Text.line(active ? "<green><bold>Clan-Trust: AN</bold></green>" : "<gray>Clan-Trust: <red>AUS</red></gray>"))
                    .lore(
                            Text.line("<gray>Aktiviere oder deaktiviere Clan-Trust"),
                            Text.line("<gray>für diesen Claim."),
                            Component.empty(),
                            Text.line("<yellow>Linksklick: <white>" + (active ? "Deaktivieren" : "Aktivieren"))
                    )
                    .glow(active)
                    .build());
        } else if (targetType == TargetType.ALLY) {
            boolean active = claim.isAllyTrustEnabled();
            inventory.setItem(SLOT_GROUP_TOGGLE, ItemBuilder.of(active ? Material.DIAMOND_BLOCK : Material.GRAY_CONCRETE)
                    .name(Text.line(active ? "<aqua><bold>Allianz-Trust: AN</bold></aqua>" : "<gray>Allianz-Trust: <red>AUS</red></gray>"))
                    .lore(
                            Text.line("<gray>Aktiviere oder deaktiviere Allianz-Trust"),
                            Text.line("<gray>für diesen Claim."),
                            Component.empty(),
                            Text.line("<yellow>Linksklick: <white>" + (active ? "Deaktivieren" : "Aktivieren"))
                    )
                    .glow(active)
                    .build());
        }

        inventory.setItem(SLOT_ALLOW_ALL, ItemBuilder.of(Material.LIME_DYE)
                .name(Text.line("<green>Alles aktivieren"))
                .lore(Text.line("<gray>Linksklick, alle Rechte aktivieren."))
                .model(ctx.config().itemModel("permissions-allow-all"))
                .build());

        inventory.setItem(SLOT_DENY_ALL, ItemBuilder.of(Material.RED_DYE)
                .name(Text.line("<red>Alles deaktivieren"))
                .lore(Text.line("<gray>Linksklick, alle Rechte deaktivieren."))
                .model(ctx.config().itemModel("permissions-deny-all"))
                .build());
    }

    @Override
    public void onClick(Player player, int slot, ClickType clickType) {
        Claim current = ctx.claims().getOwned(player.getUniqueId(), claim.id());
        if (current == null) {
            player.closeInventory();
            return;
        }
        if (slot == SLOT_BACK) {
            new TrustGui(ctx, current).open(player);
            return;
        }
        if (slot == SLOT_GROUP_TOGGLE && (targetType == TargetType.CLAN || targetType == TargetType.ALLY)) {
            if (targetType == TargetType.CLAN) {
                boolean next = !current.isClanTrustEnabled();
                ctx.claims().setClanTrust(current, next, player.getUniqueId(), player.getName());
                player.sendMessage(Text.line(ctx.config().prefix() + "<green>Clan-Trust ist nun "
                        + (next ? "<bold>aktiviert</bold>" : "<red>deaktiviert</red>") + "."));
            } else {
                boolean next = !current.isAllyTrustEnabled();
                ctx.claims().setAllyTrust(current, next, player.getUniqueId(), player.getName());
                player.sendMessage(Text.line(ctx.config().prefix() + "<aqua>Allianz-Trust ist nun "
                        + (next ? "<bold>aktiviert</bold>" : "<red>deaktiviert</red>") + "."));
            }
            new PermissionsGui(ctx, current, targetType, target).open(player);
            return;
        }
        if (slot == SLOT_ALLOW_ALL) {
            applyMask(player, current, ClaimPermission.ALL_MASK);
            new PermissionsGui(ctx, current, targetType, target).open(player);
            return;
        }
        if (slot == SLOT_DENY_ALL) {
            applyMask(player, current, ClaimPermission.NONE_MASK);
            new PermissionsGui(ctx, current, targetType, target).open(player);
            return;
        }
        ClaimPermission[] perms = ClaimPermission.values();
        if (slot >= 0 && slot < perms.length) {
            int mask = currentMaskOf(current);
            mask = ClaimPermission.with(mask, perms[slot], !ClaimPermission.has(mask, perms[slot]));
            applyMask(player, current, mask);
            new PermissionsGui(ctx, current, targetType, target).open(player);
        }
    }

    private int currentMaskOf(Claim current) {
        return switch (targetType) {
            case VISITOR -> current.visitorPermissionMask();
            case CLAN -> current.clanPermissionMask();
            case ALLY -> current.allyPermissionMask();
            case PLAYER -> {
                TrustedPlayer tp = target != null ? current.trusted().get(target) : null;
                yield tp != null ? tp.permissionMask() : 0;
            }
        };
    }

    private void applyMask(Player actor, Claim current, int mask) {
        UUID actorUuid = actor.getUniqueId();
        String actorName = actor.getName();
        switch (targetType) {
            case VISITOR -> ctx.claims().setVisitorMask(current, mask, actorUuid, actorName);
            case CLAN -> ctx.claims().setClanPermissionMask(current, mask, actorUuid, actorName);
            case ALLY -> ctx.claims().setAllyPermissionMask(current, mask, actorUuid, actorName);
            case PLAYER -> {
                if (target != null) {
                    ctx.claims().setTrust(current, target, mask, actorUuid, actorName);
                }
            }
        }
    }
}
