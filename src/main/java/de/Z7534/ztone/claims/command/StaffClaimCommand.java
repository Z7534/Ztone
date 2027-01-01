package de.Z7534.ztone.claims.command;

import de.Z7534.ztone.claims.ClaimsContext;
import de.Z7534.ztone.claims.manager.BypassManager;
import de.Z7534.ztone.claims.manager.ClaimInactivityManager;
import de.Z7534.ztone.claims.manager.ClaimManager;
import de.Z7534.ztone.claims.manager.ClaimNametagManager;
import de.Z7534.ztone.claims.manager.PvPClaimBypassManager;
import de.Z7534.ztone.claims.model.ChunkPos;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.ClaimLogEntry;
import de.Z7534.ztone.claims.model.ClaimPermission;
import de.Z7534.ztone.claims.model.PlayerData;
import de.Z7534.ztone.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class StaffClaimCommand implements CommandExecutor, TabCompleter {

    private static final DateTimeFormatter LOG_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private final ClaimsContext ctx;
    private final PvPClaimBypassCommand pvpBypassCommand;
    private final ClaimNametagCommand nametagCommand;

    public StaffClaimCommand(ClaimsContext ctx) {
        this.ctx = ctx;
        this.pvpBypassCommand = new PvPClaimBypassCommand(ctx);
        this.nametagCommand = new ClaimNametagCommand(ctx);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung: /staffclaim <addclaims|removeclaims|info|loginfo|tp|unclaim|unclaimhere|unclaimhereonly|trust|ban|bypass|pvp|nametags|merge|inactivity|cleanup|reload> ..."));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "addclaims" -> handleAddRemove(sender, args, true);
            case "removeclaims" -> handleAddRemove(sender, args, false);
            case "info" -> handleInfo(sender, args);
            case "loginfo" -> handleLogInfo(sender, args);
            case "tp" -> handleTeleport(sender, args);
            case "unclaim" -> handleUnclaim(sender, args);
            case "unclaimhere" -> handleUnclaimHere(sender);
            case "unclaimhereonly" -> handleUnclaimHereOnly(sender);
            case "trust" -> handleTrustOrBan(sender, args, true);
            case "ban" -> handleTrustOrBan(sender, args, false);
            case "bypass" -> handleBypass(sender, args);
            case "pvp" -> pvpBypassCommand.onCommand(sender, command, label, Arrays.copyOfRange(args, 1, args.length));
            case "nametags" -> nametagCommand.onCommand(sender, command, label, Arrays.copyOfRange(args, 1, args.length));
            case "inactivity" -> handleInactivity(sender, args);
            case "cleanup" -> handleInactivityCleanup(sender, args, 1);
            case "reload" -> handleReload(sender);
            case "merge" -> handleMerge(sender, args);
            default -> sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cUnbekannter Unterbefehl."));
        }
        return true;
    }

    private boolean requirePerm(CommandSender sender, String perm) {
        if (!sender.hasPermission(perm)) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return false;
        }
        return true;
    }

    private void handleBypass(CommandSender sender, String[] args) {
        if (!requirePerm(sender, BypassManager.PERMISSION)) return;

        if (args.length >= 3) {
            if (!requirePerm(sender, "claims.admin.bypass.other")) return;
            String mode = args[1].toLowerCase(Locale.ROOT);
            boolean enable;
            if (mode.equals("on")) {
                enable = true;
            } else if (mode.equals("off")) {
                enable = false;
            } else {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung: /staffclaim bypass <on|off> <spieler>"));
                return;
            }
            String targetName = args[2];
            Player target = Bukkit.getPlayer(targetName);
            if (target == null) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cSpieler nicht online oder nicht gefunden: " + targetName));
                return;
            }
            ctx.bypass().setExplicitActive(target.getUniqueId(), enable);
            if (ctx.nametags() != null) {
                ctx.nametags().updatePlayer(target, target.getLocation());
            }
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§aBypass für " + target.getName() + " wurde " + (enable ? "aktiviert" : "deaktiviert") + "."));
            target.sendMessage(Text.line(ctx.config().prefix()
                    + ctx.config().message(enable ? "bypass-enabled" : "bypass-disabled")));
            return;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung für Konsole: /staffclaim bypass <on|off> <spieler>"));
            return;
        }

        boolean enable;
        if (args.length >= 2) {
            String mode = args[1].toLowerCase(Locale.ROOT);
            if (mode.equals("on")) {
                enable = true;
            } else if (mode.equals("off")) {
                enable = false;
            } else {
                sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("bypass-usage")));
                return;
            }
            ctx.bypass().setActive(player.getUniqueId(), enable);
        } else {
            enable = ctx.bypass().toggle(player);
        }

        if (ctx.nametags() != null) {
            ctx.nametags().updatePlayer(player, player.getLocation());
        }

        sender.sendMessage(Text.line(ctx.config().prefix()
                + ctx.config().message(enable ? "bypass-enabled" : "bypass-disabled")));
    }

    private void handleAddRemove(CommandSender sender, String[] args, boolean add) {
        String perm = add ? "claims.admin.addclaims" : "claims.admin.removeclaims";
        if (!requirePerm(sender, perm)) return;
        if (args.length < 3) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung: /staffclaim " + args[0] + " <spieler> <zahl>"));
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cUngültige Zahl: " + args[2]));
            return;
        }
        if (amount <= 0) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cDie Zahl muss größer als 0 sein."));
            return;
        }
        String name = args[1];
        ctx.lookup().resolve(name).thenAccept(opt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
            if (opt.isEmpty()) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cSpieler nicht gefunden: " + name));
                return;
            }
            var resolved = opt.get();
            ctx.claims().ensurePlayerData(resolved.uuid(), resolved.name());
            var pd = ctx.claims().findPlayerData(resolved.uuid()).orElseThrow();
            long updated = (long) pd.bonusClaimSlots() + (add ? amount : -(long) amount);
            pd.setBonusClaimSlots((int) Math.max(0L, Math.min(Integer.MAX_VALUE, updated)));
            ctx.claims().savePlayerAsync(pd);
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§a" + resolved.name() + " hat jetzt " + pd.bonusClaimSlots() + " Bonus-Claim-Slots."));
        }));
    }

    private void handleInfo(CommandSender sender, String[] args) {
        if (!requirePerm(sender, "claims.admin.info")) return;
        if (args.length < 2) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung: /staffclaim info <spieler>"));
            return;
        }
        String name = args[1];
        ctx.lookup().resolveOwner(name).thenAccept(opt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
            if (opt.isEmpty()) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cSpieler nicht gefunden: " + name));
                return;
            }
            var resolved = opt.get();
            List<Claim> claims = ctx.claims().claimsOf(resolved.uuid());
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6Claims von " + resolved.name() + " (" + claims.size() + "):"));
            int i = 1;
            for (Claim c : claims) {
                int[] box = c.boundingBox();
                sender.sendMessage("§7#" + i + " §f" + c.name() + " §7- Welt: " + c.world()
                        + " - Chunks: " + c.chunks().size() + " (" + box[4] + "x" + box[5] + ")"
                        + " - Fläche: " + c.areaBlocks());
                i++;
            }
        }));
    }

    private void handleLogInfo(CommandSender sender, String[] args) {
        if (!sender.hasPermission("claims.admin.info") && !sender.hasPermission("claims.admin.loginfo") && !sender.hasPermission("claims.admin")) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return;
        }

        if (args.length >= 3 && !isInteger(args[1])) {
            int pageArg = 1;
            if (args.length >= 4) {
                try {
                    pageArg = Math.max(1, Integer.parseInt(args[3]));
                } catch (NumberFormatException ignored) {}
            }
            final int page = pageArg;
            withClaim(sender, args[1], args[2], claim -> {
                Bukkit.getScheduler().runTaskAsynchronously(ctx.plugin(), () -> {
                    List<ClaimLogEntry> logs = ctx.claims().getLogsForClaim(claim.id(), 100);
                    Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                        renderClaimLogs(sender, claim.name(), claim.id(), ctx.claims().resolvePlayerName(claim.owner()),
                                claim.world(), null, logs, page, "/staffclaim loginfo " + args[1] + " " + args[2] + " ");
                    });
                });
            });
            return;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung für Konsole: /staffclaim loginfo <spieler> <claimnr> [seite]"));
            return;
        }

        int page = 1;
        if (args.length >= 2) {
            try {
                page = Math.max(1, Integer.parseInt(args[1]));
            } catch (NumberFormatException ex) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cUngültige Seitenzahl: " + args[1] + ". Nutze: /staffclaim loginfo [seite] oder /staffclaim loginfo <spieler> <claimnr>"));
                return;
            }
        }

        Location loc = player.getLocation();
        String world = loc.getWorld() != null ? loc.getWorld().getName() : "world";
        int chunkX = loc.getBlockX() >> 4;
        int chunkZ = loc.getBlockZ() >> 4;
        ChunkPos pos = new ChunkPos(world, chunkX, chunkZ);
        Claim currentClaim = ctx.claims().getClaimAt(pos);

        final int targetPage = page;
        Bukkit.getScheduler().runTaskAsynchronously(ctx.plugin(), () -> {
            List<ClaimLogEntry> logs = ctx.claims().getLogsForLocation(world, chunkX, chunkZ, currentClaim != null ? currentClaim.id() : null, 100);
            Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                String claimName = currentClaim != null ? currentClaim.name() : null;
                Long claimId = currentClaim != null ? currentClaim.id() : null;
                String ownerName = currentClaim != null ? ctx.claims().resolvePlayerName(currentClaim.owner()) : null;
                renderClaimLogs(sender, claimName, claimId, ownerName, world, pos, logs, targetPage, "/staffclaim loginfo ");
            });
        });
    }

    private void renderClaimLogs(CommandSender sender, String claimName, Long claimId, String ownerName,
                                 String world, ChunkPos pos, List<ClaimLogEntry> logs, int page, String paginationBaseCmd) {
        if (logs.isEmpty()) {
            if (claimName != null) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cKeine Logs für Claim '" + claimName + "' (ID: " + claimId + ") gefunden."));
            } else if (pos != null) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cHier befindet sich kein Claim und es wurden keine Logs für Chunk (" + pos.x() + ", " + pos.z() + ") gefunden."));
            } else {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cKeine Logs gefunden."));
            }
            return;
        }

        int perPage = 6;
        int total = logs.size();
        int maxPage = Math.max(1, (int) Math.ceil((double) total / perPage));
        if (page > maxPage) page = maxPage;

        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8§m--------------------------------------------------"));
        if (claimName != null && claimId != null) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6§lClaim-Loginfo §8» §e" + claimName + " §7(ID: §f" + claimId + "§7)"));
            if (ownerName != null) {
                String chunkStr = pos != null ? (" §8| §7Chunk: §f" + pos.x() + ", " + pos.z()) : "";
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Besitzer: §e" + ownerName + " §8| §7Welt: §f" + world + chunkStr));
            }
        } else if (pos != null) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6§lChunk-Loginfo §8» §7Kein aktiver Claim"));
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Welt: §f" + world + " §8| §7Chunk: §f" + pos.x() + ", " + pos.z()));
        }
        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8§m--------------------------------------------------"));

        int fromIndex = (page - 1) * perPage;
        int toIndex = Math.min(fromIndex + perPage, total);
        for (int i = fromIndex; i < toIndex; i++) {
            ClaimLogEntry entry = logs.get(i);
            String actionBadge = formatActionBadge(entry.action());
            String timeStr = LOG_DATE_FORMATTER.format(Instant.ofEpochMilli(entry.timestamp()));
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8[§7" + timeStr + "§8] " + actionBadge + " §7von §e" + entry.playerName()));
            if (entry.details() != null && !entry.details().isBlank()) {
                sender.sendMessage(" §8└ §7" + entry.details());
            }
        }

        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8§m--------------------------------------------------"));
        if (maxPage > 1) {
            int next = page < maxPage ? page + 1 : 1;
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Seite §e" + page + "§7/§e" + maxPage + " §8(§7" + total + " Einträge§8) §8- §7Weiter mit: §e" + paginationBaseCmd + next));
        } else {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Insgesamt §e" + total + " §7Eintrag/Einträge."));
        }
    }

    private String formatActionBadge(String action) {
        if (action == null) return "§e[INFO]";
        return switch (action.toUpperCase(Locale.ROOT)) {
            case "CLAIM" -> "§a[CLAIM]";
            case "UNCLAIM" -> "§c[UNCLAIM]";
            case "ADMIN_UNCLAIM" -> "§4[ADMIN-UNCLAIM]";
            case "DELETE" -> "§4[GELÖSCHT]";
            case "TRANSFER" -> "§b[TRANSFER]";
            case "INACTIVITY_TRANSFER" -> "§6[HIGHTEAM-ÜBERNAHME]";
            case "MERGE" -> "§d[MERGE]";
            case "RENAME" -> "§e[UMBENANNT]";
            case "TRUST_ADD" -> "§a[TRUST+]";
            case "TRUST_REMOVE" -> "§c[TRUST-]";
            case "TRUST_PERMS" -> "§b[RECHTE]";
            case "MANAGER_ADD" -> "§6[TRUSTER+]";
            case "MANAGER_REMOVE" -> "§e[TRUSTER-]";
            case "CLAN_TRUST" -> "§2[CLAN-TRUST]";
            case "ALLY_TRUST" -> "§3[ALLIANZ-TRUST]";
            case "VISITOR_PERMS" -> "§e[BESUCHER]";
            case "BAN_ADD" -> "§4[BAN]";
            case "BAN_REMOVE" -> "§a[UNBAN]";
            case "BAN_ALL" -> "§c[BAN-ALL]";
            default -> "§e[" + action + "]";
        };
    }

    private boolean isInteger(String s) {
        if (s == null || s.isBlank()) return false;
        try {
            Integer.parseInt(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void handleTeleport(CommandSender sender, String[] args) {
        if (!requirePerm(sender, "claims.admin.teleport")) return;
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("player-only")));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung: /staffclaim tp <spieler> <claimnr>"));
            return;
        }
        withClaim(sender, args[1], args[2], claim -> {
            World world = Bukkit.getWorld(claim.world());
            if (world == null) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cWelt nicht gefunden: " + claim.world()));
                return;
            }
            int[] box = claim.boundingBox();
            double midX = (box[0] + box[2]) / 2.0;
            double midZ = (box[1] + box[3]) / 2.0;
            ChunkPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (ChunkPos pos : claim.chunks()) {
                double dx = pos.x() - midX;
                double dz = pos.z() - midZ;
                double dist = dx * dx + dz * dz;
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos;
                }
            }
            if (best == null) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cDieser Claim hat keine Chunks."));
                return;
            }
            int centerX = (best.x() << 4) + 8;
            int centerZ = (best.z() << 4) + 8;
            int y = findTeleportY(world, centerX, centerZ);
            player.teleport(new Location(world, centerX + 0.5, y, centerZ + 0.5));
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§aZu " + claim.name() + " teleportiert."));
        });
    }

    private int findTeleportY(World world, int x, int z) {
        if (world.getEnvironment() == World.Environment.NETHER) {
            for (int y = 120; y > world.getMinHeight() + 5; y--) {
                var ground = world.getBlockAt(x, y, z);
                Material type = ground.getType();
                if (type.isSolid() && type != Material.MAGMA_BLOCK
                        && world.getBlockAt(x, y + 1, z).isPassable() && !world.getBlockAt(x, y + 1, z).isLiquid()
                        && world.getBlockAt(x, y + 2, z).isPassable() && !world.getBlockAt(x, y + 2, z).isLiquid()) {
                    return y + 1;
                }
            }
        }
        return world.getHighestBlockYAt(x, z) + 1;
    }

    private void handleUnclaim(CommandSender sender, String[] args) {
        if (!sender.hasPermission("claims.admin.unclaim") && !ClaimManager.canManageHighTeamClaim(sender)) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung: /staffclaim unclaim <spieler> <claimnr>"));
            return;
        }
        withClaim(sender, args[1], args[2], claim -> {
            if (ClaimManager.isHighTeamClaim(claim)) {
                if (!ClaimManager.canManageHighTeamClaim(sender)) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("highteam-unclaim-denied")));
                    return;
                }
            } else if (!sender.hasPermission("claims.admin.unclaim")) {
                sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
                return;
            }
            UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : null;
            String actorName = sender.getName();
            ctx.claims().deleteClaim(claim, actorUuid, actorName);
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§a" + claim.name() + " wurde gelöscht."));
        });
    }

    private void handleUnclaimHere(CommandSender sender) {
        if (!sender.hasPermission("claims.admin.unclaim") && !ClaimManager.canManageHighTeamClaim(sender)) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("player-only")));
            return;
        }
        Claim claim = ctx.claims().getClaimAt(player.getLocation());
        if (claim == null) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cHier befindet sich kein Claim."));
            return;
        }
        if (ClaimManager.isHighTeamClaim(claim)) {
            if (!ClaimManager.canManageHighTeamClaim(sender)) {
                sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("highteam-unclaim-denied")));
                return;
            }
        } else if (!sender.hasPermission("claims.admin.unclaim")) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return;
        }
        UUID actorUuid = player.getUniqueId();
        String actorName = player.getName();
        ctx.claims().deleteClaim(claim, actorUuid, actorName);
        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§a" + claim.name() + " wurde gelöscht."));
    }

    private void handleUnclaimHereOnly(CommandSender sender) {
        if (!sender.hasPermission("claims.admin.unclaim") && !ClaimManager.canManageHighTeamClaim(sender)) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("player-only")));
            return;
        }
        Location loc = player.getLocation();
        ChunkPos pos = new ChunkPos(loc.getWorld().getName(), loc.getBlockX() >> 4, loc.getBlockZ() >> 4);
        Claim claim = ctx.claims().getClaimAt(pos);
        if (claim == null) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cHier befindet sich kein Claim."));
            return;
        }
        if (ClaimManager.isHighTeamClaim(claim)) {
            if (!ClaimManager.canManageHighTeamClaim(sender)) {
                sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("highteam-unclaim-denied")));
                return;
            }
        } else if (!sender.hasPermission("claims.admin.unclaim")) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return;
        }
        UUID actorUuid = player.getUniqueId();
        String actorName = player.getName();
        boolean ok = ctx.claims().unclaimSingleChunk(pos, actorUuid, actorName);
        if (ok) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§aDer Chunk (" + pos.x() + ", " + pos.z() + ") von Claim " + claim.name() + " wurde erfolgreich ungeclaimt."));
        } else {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cFehler beim Unclaimen des Chunks."));
        }
    }

    private void handleTrustOrBan(CommandSender sender, String[] args, boolean trust) {
        if (!requirePerm(sender, trust ? "claims.admin.trust" : "claims.admin.ban")) return;
        if (args.length < 4) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cVerwendung: /staffclaim " + args[0] + " <spieler> <claimnr|all> <add|remove|list> [spieler2]"));
            return;
        }
        String action = args[3].toLowerCase(Locale.ROOT);

        if (args[2].equalsIgnoreCase("all") || args[2].equals("*")) {
            ctx.lookup().resolveOwner(args[1]).thenAccept(opt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                if (opt.isEmpty()) {
                    sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cSpieler nicht gefunden: " + args[1]));
                    return;
                }
                var ownerResolved = opt.get();
                if (ClaimManager.isHighTeamOwner(ownerResolved.uuid())
                        && !action.equals("list")
                        && !ClaimManager.canManageHighTeamClaim(sender)) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("highteam-unclaim-denied")));
                    return;
                }
                List<Claim> claims = ctx.claims().claimsOf(ownerResolved.uuid());
                if (claims.isEmpty()) {
                    sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§c" + ownerResolved.name() + " besitzt keine Claims."));
                    return;
                }
                if (action.equals("list")) {
                    sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6Übersicht aller Claims von " + ownerResolved.name() + ":"));
                    for (Claim c : claims) {
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§e" + c.name() + ": §7" + (trust ? c.trusted().keySet().size() : c.banned().size()) + " Einträge"));
                    }
                    return;
                }
                if (args.length < 5) {
                    sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cEs fehlt der Zielspieler."));
                    return;
                }
                ctx.lookup().resolve(args[4]).thenAccept(targetOpt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                    if (targetOpt.isEmpty()) {
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cSpieler nicht gefunden: " + args[4]));
                        return;
                    }
                    var targetResolved = targetOpt.get();
                    ctx.claims().ensurePlayerData(targetResolved.uuid(), targetResolved.name());
                    UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : null;
                    String actorName = sender.getName();
                    int count = 0;
                    for (Claim c : claims) {
                        if (trust) {
                            if (action.equals("add")) {
                                ctx.claims().setTrust(c, targetResolved.uuid(), ClaimPermission.ALL_MASK, actorUuid, actorName);
                            } else {
                                ctx.claims().removeTrust(c, targetResolved.uuid(), actorUuid, actorName);
                            }
                            count++;
                        } else {
                            if (action.equals("add")) {
                                if (!c.isOwner(targetResolved.uuid())) {
                                    ctx.claims().setBan(c, targetResolved.uuid(), actorUuid, actorName);
                                    ctx.banEnforcer().handleBan(c, targetResolved.uuid(), sender.getName());
                                    count++;
                                }
                            } else {
                                ctx.claims().removeBan(c, targetResolved.uuid(), actorUuid, actorName);
                                count++;
                            }
                        }
                    }
                    if (trust) {
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§aTrust für " + targetResolved.name() + " auf " + count + " Claim(s) von " + ownerResolved.name() + " aktualisiert."));
                    } else {
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§a" + (action.equals("add") ? "Ban" : "Unban") + " für " + targetResolved.name() + " auf " + count + " Claim(s) von " + ownerResolved.name() + " durchgeführt (Bulk-Ban)."));
                    }
                }));
            }));
            return;
        }

        withClaim(sender, args[1], args[2], claim -> {
            switch (action) {
                case "list" -> {
                    if (trust) {
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8§m--------------------------------------------------"));
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6§lTrust-Übersicht §8» §e" + claim.name() + " §7(ID: §f" + claim.id() + "§7)"));
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Clan-Trust: " + (claim.isClanTrustEnabled()
                                ? "§aAN §8(§f" + ClaimPermission.formatMask(claim.clanPermissionMask()) + "§8)"
                                : "§cAUS §8(§7Rechte: " + ClaimPermission.formatMask(claim.clanPermissionMask()) + "§8)")));
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Allianz-Trust: " + (claim.isAllyTrustEnabled()
                                ? "§bAN §8(§f" + ClaimPermission.formatMask(claim.allyPermissionMask()) + "§8)"
                                : "§cAUS §8(§7Rechte: " + ClaimPermission.formatMask(claim.allyPermissionMask()) + "§8)")));
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Besucher-Rechte: §f" + ClaimPermission.formatMask(claim.visitorPermissionMask())));
                        if (claim.trusted().isEmpty()) {
                            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Getrustete Spieler: §8Keine"));
                        } else {
                            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6Getrustete Spieler (" + claim.trusted().size() + "):"));
                            claim.trusted().forEach((u, tp) -> {
                                String mgrTag = claim.isManager(u) ? " §6[★ Truster/Co-Owner]" : "";
                                sender.sendMessage("§7- §f" + nameOf(u) + mgrTag + " §8» §7" + ClaimPermission.formatMask(tp.permissionMask()));
                            });
                        }
                        final long claimId = claim.id();
                        Bukkit.getScheduler().runTaskAsynchronously(ctx.plugin(), () -> {
                            List<ClaimLogEntry> logs = ctx.claims().getLogsForClaim(
                                    claimId, de.Z7534.ztone.claims.gui.ClaimLogGui.Filter.TRUST.actions(), 8);
                            Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6Letzter Trust-Verlauf:"));
                                if (logs.isEmpty()) {
                                    sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8  Keine Verlaufseinträge vorhanden."));
                                } else {
                                    for (ClaimLogEntry entry : logs) {
                                        String timeStr = LOG_DATE_FORMATTER.format(Instant.ofEpochMilli(entry.timestamp()));
                                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8[§7" + timeStr + "§8] " + formatActionBadge(entry.action()) + " §7von §e" + entry.playerName()));
                                        if (entry.details() != null && !entry.details().isBlank()) {
                                            sender.sendMessage(" §8└ §7" + entry.details());
                                        }
                                    }
                                }
                                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8§m--------------------------------------------------"));
                            });
                        });
                    } else {
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8§m--------------------------------------------------"));
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6§lBan-Übersicht §8» §e" + claim.name() + " §7(Ban-All: " + (claim.isBanAll() ? "§cAktiv" : "§7Inaktiv") + "§7)"));
                        if (claim.banned().isEmpty()) {
                            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§7Gebannte Spieler: §8Keine"));
                        } else {
                            claim.banned().forEach(u -> sender.sendMessage("§7- §f" + nameOf(u)));
                        }
                        final long claimId = claim.id();
                        Bukkit.getScheduler().runTaskAsynchronously(ctx.plugin(), () -> {
                            List<ClaimLogEntry> logs = ctx.claims().getLogsForClaim(
                                    claimId, de.Z7534.ztone.claims.gui.ClaimLogGui.Filter.BAN.actions(), 8);
                            Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§6Letzter Ban-Verlauf:"));
                                if (logs.isEmpty()) {
                                    sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8  Keine Verlaufseinträge vorhanden."));
                                } else {
                                    for (ClaimLogEntry entry : logs) {
                                        String timeStr = LOG_DATE_FORMATTER.format(Instant.ofEpochMilli(entry.timestamp()));
                                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8[§7" + timeStr + "§8] " + formatActionBadge(entry.action()) + " §7von §e" + entry.playerName()));
                                        if (entry.details() != null && !entry.details().isBlank()) {
                                            sender.sendMessage(" §8└ §7" + entry.details());
                                        }
                                    }
                                }
                                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§8§m--------------------------------------------------"));
                            });
                        });
                    }
                }
                case "add", "remove" -> {
                    if (ClaimManager.isHighTeamClaim(claim) && !ClaimManager.canManageHighTeamClaim(sender)) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("highteam-unclaim-denied")));
                        return;
                    }
                    if (args.length < 5) {
                        sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cEs fehlt der Zielspieler."));
                        return;
                    }
                    UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : null;
                    String actorName = sender.getName();
                    String targetInput = args[4];
                    if (!trust && (targetInput.equals("*") || targetInput.equalsIgnoreCase("alle") || targetInput.equalsIgnoreCase("all"))) {
                        boolean banState = action.equals("add");
                        Claim fresh = ctx.claims().getById(claim.id());
                        if (fresh != null) {
                            ctx.claims().setBanAll(fresh, banState, actorUuid, actorName);
                            if (banState) {
                                ctx.banEnforcer().handleBanAll(fresh, sender.getName());
                            }
                            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§aAlle fremden Spieler wurden auf " + fresh.name() + (banState ? " gebannt." : " entbannt.")));
                        }
                        return;
                    }
                    ctx.lookup().resolve(args[4]).thenAccept(opt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                        if (opt.isEmpty()) {
                            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cSpieler nicht gefunden: " + args[4]));
                            return;
                        }
                        var resolved = opt.get();
                        ctx.claims().ensurePlayerData(resolved.uuid(), resolved.name());
                        Claim fresh = ctx.claims().getById(claim.id());
                        if (fresh == null) {
                            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cDieser Claim existiert nicht mehr."));
                            return;
                        }
                        if (!trust && action.equals("add") && fresh.isOwner(resolved.uuid())) {
                            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("cannot-ban-owner")));
                            return;
                        }
                        if (trust) {
                            if (action.equals("add")) {
                                ctx.claims().setTrust(fresh, resolved.uuid(), ClaimPermission.ALL_MASK, actorUuid, actorName);
                                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§a" + resolved.name() + " wurde Trust auf " + fresh.name() + " gegeben."));
                            } else {
                                ctx.claims().removeTrust(fresh, resolved.uuid(), actorUuid, actorName);
                                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§a" + resolved.name() + " wurde der Trust entzogen."));
                            }
                        } else {
                            if (action.equals("add")) {
                                ctx.claims().setBan(fresh, resolved.uuid(), actorUuid, actorName);
                                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§a" + resolved.name() + " wurde von " + fresh.name() + " gebannt."));
                                ctx.banEnforcer().handleBan(fresh, resolved.uuid(), sender.getName());
                            } else {
                                ctx.claims().removeBan(fresh, resolved.uuid(), actorUuid, actorName);
                                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§a" + resolved.name() + " wurde entbannt."));
                            }
                        }
                    }));
                }
                default -> sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cUnbekannte Aktion: " + action));
            }
        });
    }

    private void handleReload(CommandSender sender) {
        if (!requirePerm(sender, "claims.admin.reload")) return;
        try {
            if (ctx.plugin() instanceof de.Z7534.ztone.Ztone ztone && ztone.getClaims() != null) {
                ztone.getClaims().reloadConfig();
            } else {
                ctx.config().reload();
            }
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§aKonfiguration und Nachrichten (config.yml, messages.yml) wurden neu geladen."));
        } catch (Exception ex) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cFehler beim Neuladen der Konfiguration: " + ex.getMessage()));
            ctx.plugin().getLogger().warning("Fehler beim /staffclaim reload: " + ex.getMessage());
        }
    }

    private String nameOf(UUID uuid) {
        String n = Bukkit.getOfflinePlayer(uuid).getName();
        return n != null ? n : uuid.toString();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();

        if (args.length == 1) {
            List<String> subs = new ArrayList<>();
            addIfPerm(subs, sender, "addclaims", "claims.admin.addclaims");
            addIfPerm(subs, sender, "removeclaims", "claims.admin.removeclaims");
            addIfPerm(subs, sender, "info", "claims.admin.info");
            addIfPerm(subs, sender, "loginfo", "claims.admin.info");
            addIfPerm(subs, sender, "tp", "claims.admin.teleport");
            addIfPerm(subs, sender, "unclaim", "claims.admin.unclaim");
            addIfPerm(subs, sender, "unclaimhere", "claims.admin.unclaim");
            addIfPerm(subs, sender, "unclaimhereonly", "claims.admin.unclaim");
            addIfPerm(subs, sender, "trust", "claims.admin.trust");
            addIfPerm(subs, sender, "ban", "claims.admin.ban");
            addIfPerm(subs, sender, "bypass", BypassManager.PERMISSION);
            addIfPerm(subs, sender, "pvp", PvPClaimBypassManager.PERMISSION);
            addIfPerm(subs, sender, "nametags", ClaimNametagManager.PERMISSION);
            addIfPerm(subs, sender, "inactivity", "claims.admin.inactivity");
            addIfPerm(subs, sender, "cleanup", "claims.admin.inactivity");
            addIfPerm(subs, sender, "reload", "claims.admin.reload");
            addIfPerm(subs, sender, "merge", "claims.admin");
            StringUtil.copyPartialMatches(args[0], subs, out);
            Collections.sort(out);
            return out;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("pvp")) {
            return pvpBypassCommand.onTabComplete(sender, command, alias, Arrays.copyOfRange(args, 1, args.length));
        }

        if (sub.equals("nametags")) {
            return nametagCommand.onTabComplete(sender, command, alias, Arrays.copyOfRange(args, 1, args.length));
        }

        if (args.length == 2) {
            switch (sub) {
                case "addclaims", "removeclaims", "merge" -> {
                    StringUtil.copyPartialMatches(args[1], getKnownPlayerNames(), out);
                    Collections.sort(out);
                }
                case "info", "loginfo", "tp", "unclaim", "trust", "ban" -> {
                    StringUtil.copyPartialMatches(args[1], getKnownOwnerNames(), out);
                    Collections.sort(out);
                }
                case "bypass" -> {
                    if (sender.hasPermission(BypassManager.PERMISSION)) {
                        StringUtil.copyPartialMatches(args[1], List.of("on", "off"), out);
                    }
                }
                case "inactivity" -> {
                    if (sender.hasPermission("claims.admin.inactivity") || sender.hasPermission("claims.admin")) {
                        StringUtil.copyPartialMatches(args[1], List.of("exempt", "unexempt", "list", "info", "reset", "cleanup", "restore", "syncrights"), out);
                        Collections.sort(out);
                    }
                }
                case "cleanup" -> {
                    if (sender.hasPermission("claims.admin.inactivity") || sender.hasPermission("claims.admin")) {
                        StringUtil.copyPartialMatches(args[1], List.of(ClaimInactivityManager.formatDays(ctx.config().inactivityCleanupDays()), "confirm"), out);
                    }
                }
                default -> {
                }
            }
            return out;
        }

        if (args.length == 3) {
            switch (sub) {
                case "tp", "unclaim", "loginfo" -> StringUtil.copyPartialMatches(args[2], claimNumbersFor(args[1]), out);
                case "trust", "ban" -> {
                    List<String> numbers = new ArrayList<>(claimNumbersFor(args[1]));
                    numbers.add("all");
                    StringUtil.copyPartialMatches(args[2], numbers, out);
                }
                case "bypass" -> {
                    if (sender.hasPermission("claims.admin.bypass.other")) {
                        StringUtil.copyPartialMatches(args[2], getKnownPlayerNames(), out);
                    }
                }
                case "inactivity" -> {
                    String action = args[1].toLowerCase(Locale.ROOT);
                    if (action.equals("exempt") || action.equals("unexempt") || action.equals("info") || action.equals("reset")) {
                        StringUtil.copyPartialMatches(args[2], getKnownPlayerNames(), out);
                        Collections.sort(out);
                    } else if (action.equals("cleanup")) {
                        StringUtil.copyPartialMatches(args[2], List.of(ClaimInactivityManager.formatDays(ctx.config().inactivityCleanupDays()), "confirm"), out);
                    }
                }
                case "cleanup" -> {
                    if (!"confirm".equalsIgnoreCase(args[1])) {
                        StringUtil.copyPartialMatches(args[2], List.of("confirm"), out);
                    }
                }
                default -> {
                }
            }
            return out;
        }

        if (args.length == 4) {
            if (sub.equals("trust") || sub.equals("ban")) {
                StringUtil.copyPartialMatches(args[3], List.of("add", "remove", "list"), out);
            } else if (sub.equals("inactivity") && args[1].equalsIgnoreCase("exempt")) {
                StringUtil.copyPartialMatches(args[3], List.of("on", "off"), out);
            } else if (sub.equals("inactivity") && args[1].equalsIgnoreCase("cleanup") && !"confirm".equalsIgnoreCase(args[2])) {
                StringUtil.copyPartialMatches(args[3], List.of("confirm"), out);
            }
            return out;
        }

        if (args.length == 5) {
            if ((sub.equals("trust") || sub.equals("ban"))
                    && (args[3].equalsIgnoreCase("add") || args[3].equalsIgnoreCase("remove"))) {
                if (sub.equals("ban")) {
                    out.add("*");
                    out.add("alle");
                }
                StringUtil.copyPartialMatches(args[4], getKnownPlayerNames(), out);
                Collections.sort(out);
            }
            return out;
        }

        return out;
    }

    private void addIfPerm(List<String> list, CommandSender sender, String name, String perm) {
        if (sender.hasPermission(perm) || sender.hasPermission("claims.admin")) {
            list.add(name);
        }
    }

    private List<String> getKnownPlayerNames() {
        Set<String> nameSet = ctx.claims().getKnownPlayerNames();
        List<String> names = new ArrayList<>(nameSet);
        Collections.sort(names);
        return names;
    }

    private List<String> getKnownOwnerNames() {
        Set<String> nameSet = new HashSet<>(ctx.claims().getKnownPlayerNames());
        if (!ctx.claims().claimsOf(ClaimManager.HIGHTEAM_OWNER_UUID).isEmpty()) {
            nameSet.add(ClaimManager.HIGHTEAM_OWNER_NAME);
        }
        List<String> names = new ArrayList<>(nameSet);
        Collections.sort(names);
        return names;
    }

    private List<String> claimNumbersFor(String playerName) {
        UUID targetUuid = null;
        if (ClaimManager.HIGHTEAM_OWNER_NAME.equalsIgnoreCase(playerName)) {
            targetUuid = ClaimManager.HIGHTEAM_OWNER_UUID;
        } else {
            for (PlayerData pd : ctx.claims().getAllPlayerData()) {
                if (pd.name().equalsIgnoreCase(playerName)) {
                    targetUuid = pd.uuid();
                    break;
                }
            }
        }
        if (targetUuid == null) {
            return Collections.emptyList();
        }
        List<Claim> claims = ctx.claims().claimsOf(targetUuid);
        List<String> numbers = new ArrayList<>();
        for (int i = 1; i <= claims.size(); i++) {
            numbers.add(String.valueOf(i));
        }
        return numbers;
    }

    private void withClaim(CommandSender sender, String playerName, String claimNrArg, java.util.function.Consumer<Claim> action) {
        int claimNr;
        try {
            claimNr = Integer.parseInt(claimNrArg);
        } catch (NumberFormatException ex) {
            sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cUngültige Claim-Nummer: " + claimNrArg));
            return;
        }
        ctx.lookup().resolveOwner(playerName).thenAccept(opt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
            if (opt.isEmpty()) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cSpieler nicht gefunden: " + playerName));
                return;
            }
            var resolved = opt.get();
            List<Claim> claims = ctx.claims().claimsOf(resolved.uuid());
            if (claimNr < 1 || claimNr > claims.size()) {
                sender.sendMessage(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("§cUngültige Claim-Nummer. " + resolved.name() + " hat " + claims.size() + " Claim(s)."));
                return;
            }
            action.accept(claims.get(claimNr - 1));
        }));
    }

    private void handleMerge(CommandSender sender, String[] args) {
        if (!requirePerm(sender, "claims.admin")) return;
        if (args.length >= 2 && !args[1].equalsIgnoreCase("all") && !args[1].equalsIgnoreCase("alle")) {
            String targetName = args[1];
            Optional<PlayerData> targetOpt = ctx.claims().findPlayerDataByNameBlocking(targetName);
            if (targetOpt.isEmpty()) {
                sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Spieler nicht gefunden: " + targetName));
                return;
            }
            UUID targetUuid = targetOpt.get().uuid();
            int merged = 0;
            Set<String> worlds = new HashSet<>();
            for (Claim c : ctx.claims().claimsOf(targetUuid)) {
                worlds.add(c.world());
            }
            for (String world : worlds) {
                merged += ctx.claims().mergeAdjacentClaimsFor(targetUuid, world);
            }
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("staffclaim-merge-success"), Map.of("anzahl", String.valueOf(merged), "spieler", targetName)));
        } else {
            int merged = ctx.claims().mergeAllAdjacentClaims();
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("staffclaim-merge-all"), Map.of("anzahl", String.valueOf(merged))));
        }
    }

    private void handleInactivity(CommandSender sender, String[] args) {
        if (!sender.hasPermission("claims.admin.inactivity") && !sender.hasPermission("claims.admin")) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Text.line(ctx.config().prefix() + "<gray>Verwendung: <yellow>/staffclaim inactivity <exempt|unexempt|list|info|reset|cleanup>"));
            return;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "exempt", "unexempt" -> {
                if (args.length < 3) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Verwendung: <yellow>/staffclaim inactivity " + action + " <spieler>" + (action.equals("exempt") ? " [on|off]" : "")));
                    return;
                }
                String targetName = args[2];
                Boolean explicitState = action.equals("unexempt") ? Boolean.FALSE : null;
                if (action.equals("exempt") && args.length >= 4) {
                    if (args[3].equalsIgnoreCase("on") || args[3].equalsIgnoreCase("true")) {
                        explicitState = Boolean.TRUE;
                    } else if (args[3].equalsIgnoreCase("off") || args[3].equalsIgnoreCase("false")) {
                        explicitState = Boolean.FALSE;
                    } else {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Verwendung: <yellow>/staffclaim inactivity exempt <spieler> [on|off]"));
                        return;
                    }
                }
                final Boolean desired = explicitState;
                ctx.lookup().resolve(targetName).thenAccept(opt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                    if (opt.isEmpty()) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Spieler nicht gefunden: <white>" + targetName));
                        return;
                    }
                    var resolved = opt.get();
                    ctx.claims().ensurePlayerData(resolved.uuid(), resolved.name());
                    PlayerData pd = ctx.claims().findPlayerData(resolved.uuid()).orElseThrow();
                    boolean newState = desired != null ? desired : !pd.inactivityExempt();
                    pd.setInactivityExempt(newState);
                    ctx.claims().savePlayerAsync(pd);
                    if (newState) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<green>Abmelde-Schutz für <white>" + resolved.name()
                                + " <green>aktiviert! Seine Claims werden bei Inaktivität nicht an " + ClaimManager.HIGHTEAM_OWNER_NAME + " übertragen."));
                    } else {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<yellow>Abmelde-Schutz für <white>" + resolved.name()
                                + " <yellow>deaktiviert. Es gilt wieder die " + ClaimInactivityManager.formatDays(ctx.config().inactivityCleanupDays()) + "-Tage-Regel."));
                    }
                }));
            }
            case "list" -> {
                List<PlayerData> exempt = ctx.inactivity().getExemptPlayers();
                if (exempt.isEmpty()) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<gray>Aktuell sind keine Spieler vom Inaktivitäts-Cleanup befreit."));
                    return;
                }
                sender.sendMessage(Text.line(ctx.config().prefix() + "<gold>Abgemeldete Spieler mit Claim-Schutz <dark_gray>(<yellow>" + exempt.size() + "<dark_gray>):"));
                for (PlayerData pd : exempt) {
                    int claimCount = ctx.claims().claimsOf(pd.uuid()).size();
                    long offlineMs = ctx.inactivity().getOfflineMillis(pd);
                    String status = Bukkit.getPlayer(pd.uuid()) != null ? "<green>Online" : "<gray>" + ClaimInactivityManager.formatOfflineDuration(offlineMs) + " offline";
                    sender.sendMessage(Text.line("<dark_gray> • <white>" + pd.name() + " <dark_gray>| <gray>Claims: <yellow>" + claimCount + " <dark_gray>| " + status));
                }
            }
            case "info" -> {
                if (args.length < 3) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Verwendung: <yellow>/staffclaim inactivity info <spieler>"));
                    return;
                }
                String targetName = args[2];
                ctx.lookup().resolve(targetName).thenAccept(opt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                    if (opt.isEmpty()) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Spieler nicht gefunden: <white>" + targetName));
                        return;
                    }
                    var resolved = opt.get();
                    Optional<PlayerData> pdOpt = ctx.claims().findPlayerData(resolved.uuid());
                    if (pdOpt.isEmpty()) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<gray>Keine Claim-Daten für <white>" + resolved.name() + " <gray>vorhanden."));
                        return;
                    }
                    PlayerData pd = pdOpt.get();
                    double limitDays = ctx.config().inactivityCleanupDays();
                    long thresholdMs = ClaimInactivityManager.toThresholdMillis(limitDays);
                    int claimCount = ctx.claims().claimsOf(pd.uuid()).size();
                    boolean online = Bukkit.getPlayer(pd.uuid()) != null;
                    long offlineMs = ctx.inactivity().getOfflineMillis(pd);
                    long remainingMs = Math.max(0L, thresholdMs - offlineMs);

                    sender.sendMessage(Text.line(ctx.config().prefix() + "<gold>Inaktivitäts-Status von <white>" + pd.name() + "<gold>:"));
                    sender.sendMessage(Text.line("<dark_gray> • <gray>Status: " + (online ? "<green>Online (Timer zurückgesetzt)" : "<yellow>" + ClaimInactivityManager.formatOfflineDuration(offlineMs) + " offline")));
                    sender.sendMessage(Text.line("<dark_gray> • <gray>Claims: <white>" + claimCount));
                    sender.sendMessage(Text.line("<dark_gray> • <gray>Abmelde-Schutz: " + (pd.inactivityExempt() ? "<green>Aktiv (geschützt)" : "<red>Inaktiv")));
                    if (!online && !pd.inactivityExempt()) {
                        sender.sendMessage(Text.line("<dark_gray> • <gray>Verbleibend bis " + ClaimManager.HIGHTEAM_OWNER_NAME + "-Übernahme: " + (remainingMs > 0L ? "<yellow>" + ClaimInactivityManager.formatOfflineDuration(remainingMs) : "<red>Fällig!")));
                    }
                }));
            }
            case "reset" -> {
                if (args.length < 3) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Verwendung: <yellow>/staffclaim inactivity reset <spieler>"));
                    return;
                }
                String targetName = args[2];
                ctx.lookup().resolve(targetName).thenAccept(opt -> Bukkit.getScheduler().runTask(ctx.plugin(), () -> {
                    if (opt.isEmpty()) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Spieler nicht gefunden: <white>" + targetName));
                        return;
                    }
                    var resolved = opt.get();
                    ctx.claims().ensurePlayerData(resolved.uuid(), resolved.name());
                    PlayerData pd = ctx.claims().findPlayerData(resolved.uuid()).orElseThrow();
                    pd.setLastSeen(System.currentTimeMillis());
                    ctx.claims().savePlayerAsync(pd);
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<green>Inaktivitäts-Timer für <white>" + resolved.name() + " <green>wurde zurückgesetzt."));
                }));
            }
            case "cleanup" -> handleInactivityCleanup(sender, args, 2);
            case "restore" -> {
                var res = ctx.inactivity().restoreDeletedByInactivity(true);
                var sync = ctx.inactivity().syncMissingRightsFromBackups();
                if (res.restoredClaims() == 0 && res.skippedAlreadyOccupiedClaims() == 0 && sync.updatedClaims() == 0) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<gray>Es wurden keine noch nicht wiederhergestellten Inactivity-Löschungen gefunden."));
                } else {
                    if (res.restoredClaims() > 0 || res.skippedAlreadyOccupiedClaims() > 0) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<green>Wiederherstellung abgeschlossen: <white>"
                                + res.restoredClaims() + " Claim(s) <gray>(" + res.restoredChunks() + " Chunks, "
                                + res.restoredTrusts() + " Trust-Einträge) <green>wiederhergestellt"
                                + (res.skippedOccupiedChunks() > 0
                                    ? " <dark_gray>| <yellow>" + res.skippedOccupiedChunks() + " inzwischen neu geclaimte Chunks unverändert gelassen"
                                    : "") + "."));
                    }
                    if (sync.updatedClaims() > 0) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<green>Rechte-Sync aus Backups: <white>"
                                + sync.updatedClaims() + " Claim(s) <gray>(" + sync.addedTrusts() + " Trust, "
                                + sync.addedManagers() + " Manager, " + sync.addedBans() + " Bans) <green>aktualisiert."));
                    }
                }
            }
            case "syncrights" -> {
                var sync = ctx.inactivity().syncMissingRightsFromBackups();
                if (sync.updatedClaims() == 0 && sync.missingBackupClaims() == 0) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<gray>Alle wiederhergestellten Claims haben bereits vollständige Backup-Rechte."));
                } else {
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<green>Rechte-Sync abgeschlossen: <white>"
                            + sync.updatedClaims() + " Claim(s) <gray>(" + sync.addedTrusts() + " Trust, "
                            + sync.addedManagers() + " Manager, " + sync.addedBans() + " Bans) <green>aktualisiert"
                            + (sync.missingBackupClaims() > 0
                                ? " <dark_gray>| <yellow>" + sync.missingBackupClaims() + " ohne passendes Backup"
                                : "") + "."));
                }
            }
            default -> sender.sendMessage(Text.line(ctx.config().prefix() + "<gray>Verwendung: <yellow>/staffclaim inactivity <exempt|unexempt|list|info|reset|cleanup|restore|syncrights>"));
        }
    }

    private void handleInactivityCleanup(CommandSender sender, String[] args, int firstParamIndex) {
        if (!sender.hasPermission("claims.admin.inactivity") && !sender.hasPermission("claims.admin")) {
            sender.sendMessage(Text.line(ctx.config().prefix() + ctx.config().message("no-permission")));
            return;
        }
        double days = ctx.config().inactivityCleanupDays();
        boolean confirm = false;

        for (int i = firstParamIndex; i < args.length; i++) {
            if (args[i].equalsIgnoreCase("confirm")) {
                confirm = true;
            } else {
                try {
                    double parsed = Double.parseDouble(args[i].trim().replace(',', '.'));
                    if (!Double.isFinite(parsed) || parsed <= 0.0) {
                        sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Die Tagesanzahl muss größer als 0 sein: <white>" + args[i]));
                        return;
                    }
                    days = Math.max(ClaimInactivityManager.MIN_THRESHOLD_DAYS, parsed);
                } catch (NumberFormatException ex) {
                    sender.sendMessage(Text.line(ctx.config().prefix() + "<red>Ungültige Tagesanzahl: <white>" + args[i]));
                    return;
                }
            }
        }

        String daysLabel = ClaimInactivityManager.formatDays(days);

        if (!confirm) {
            var candidates = ctx.inactivity().findInactiveCandidates(days);
            if (candidates.isEmpty()) {
                sender.sendMessage(Text.line(ctx.config().prefix() + "<green>Keine inaktiven Claims (>" + daysLabel + " Tage offline) gefunden."));
                return;
            }
            int totalClaims = candidates.stream().mapToInt(c -> c.claimCount()).sum();
            sender.sendMessage(Text.line(ctx.config().prefix() + "<yellow>Vorschau: <white>" + totalClaims + " Claim(s) <yellow>von <white>"
                    + candidates.size() + " Spieler(n) <yellow>(>" + daysLabel + " Tage offline) → Übertragung an <gold>" + ClaimManager.HIGHTEAM_OWNER_NAME + "<yellow>:"));
            int limit = Math.min(10, candidates.size());
            for (int i = 0; i < limit; i++) {
                var c = candidates.get(i);
                sender.sendMessage(Text.line("<dark_gray> • <white>" + c.name() + " <dark_gray>| <yellow>" + c.claimCount() + " Claim(s) <dark_gray>| <gray>" + ClaimInactivityManager.formatOfflineDuration(c.offlineMillis()) + " offline"));
            }
            if (candidates.size() > limit) {
                sender.sendMessage(Text.line("<dark_gray> ... <gray>und " + (candidates.size() - limit) + " weitere Spieler."));
            }
            sender.sendMessage(Text.line(ctx.config().prefix() + "<gray>Zum Ausführen: <yellow>/staffclaim inactivity cleanup " + daysLabel + " confirm"));
            return;
        }

        UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : null;
        var result = ctx.inactivity().cleanupInactive(days, actorUuid, sender.getName());
        if (result.transferredClaims() == 0) {
            sender.sendMessage(Text.line(ctx.config().prefix() + "<green>Keine inaktiven Claims (>" + daysLabel + " Tage offline) zum Übertragen gefunden."));
        } else {
            sender.sendMessage(Text.line(ctx.config().prefix() + "<green>Cleanup abgeschlossen: <white>" + result.transferredClaims()
                    + " Claim(s) <green>von <white>" + result.affectedPlayers() + " Spieler(n) <green>an <gold>"
                    + ClaimManager.HIGHTEAM_OWNER_NAME + " <green>übertragen."));
        }
    }
}
