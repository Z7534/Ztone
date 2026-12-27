package de.Z7534.ztone.clansystem.commands;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.gui.ClanChestGUI;
import de.Z7534.ztone.clansystem.gui.ClanSettingsGUI;
import de.Z7534.ztone.clansystem.managers.EconomyManager;
import de.Z7534.ztone.clansystem.managers.ClanTaxManager;
import de.Z7534.ztone.clansystem.managers.MessageManager;
import de.Z7534.ztone.clansystem.models.Clan;
import de.Z7534.ztone.clansystem.models.ClanBankTransaction;
import de.Z7534.ztone.clansystem.models.ClanMember;
import de.Z7534.ztone.clansystem.models.ClanRank;
import de.Z7534.ztone.clansystem.models.ClanWar;
import de.Z7534.ztone.clansystem.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class ClanAdminCommand implements CommandExecutor, TabCompleter {

    private final Ztone plugin;

    public ClanAdminCommand(Ztone plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("clansystem.admin")
                && !sender.hasPermission("clansystem.admin.war")
                && !sender.hasPermission("clansystem.admin.bank")
                && !sender.hasPermission("clansystem.admin.taxes")
                && !sender.hasPermission("clansystem.admin.inactivity")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "reload" -> handleReload(sender);
            case "delete" -> handleDelete(sender, args);
            case "war" -> handleWar(sender, args);
            case "setlevel" -> handleSetLevel(sender, args);
            case "setleader" -> handleSetLeader(sender, args);
            case "chest" -> handleChest(sender, args);
            case "points" -> handlePoints(sender, args);
            case "info" -> handleInfo(sender, args);
            case "forcejoin" -> handleForceJoin(sender, args);
            case "forceleave" -> handleForceLeave(sender, args);
            case "list" -> handleList(sender);
            case "settings" -> handleSettings(sender, args);
            case "bold" -> handleBold(sender, args);
            case "home" -> handleHome(sender, args);
            case "warp" -> handleWarp(sender, args);
            case "promote" -> handlePromote(sender, args);
            case "demote" -> handleDemote(sender, args);
            case "taxes" -> handleTaxes(sender, args);
            case "bank" -> handleBank(sender, args);
            case "inactivity" -> handleInactivity(sender, args);
            case "cooldown" -> handleCooldown(sender, args);
            case "log" -> handleLog(sender, args);
            default -> sendHelp(sender);
        }

        return true;
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("clansystem.admin.reload")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        plugin.reload();
        plugin.getMessageManager().send(sender, "general.reload-success");
    }

    private void handleDelete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.delete")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin delete <clanname>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[1]));
            return;
        }

        String clanName = clan.getColoredName();

        if (plugin.getConfigManager().isBroadcastClanDisbanded()) {
            plugin.getMessageManager().broadcast("broadcast.clan-disbanded",
                    MessageManager.of("clan", clanName));
        }

        plugin.getClanManager().disbandClan(clan);
        plugin.getMessageManager().send(sender, "admin.clan-deleted",
                MessageManager.of("clan", clanName));
    }

    private void handleWar(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.war") && !sender.hasPermission("clansystem.admin")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 4 || !args[3].equalsIgnoreCase("delete")) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin war <base-clan> <enemy-clan> delete"));
            return;
        }

        Clan baseClan = plugin.getClanManager().getClan(args[1]);
        if (baseClan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found", MessageManager.of("clan", args[1]));
            return;
        }

        Clan enemyClan = plugin.getClanManager().getClan(args[2]);
        if (enemyClan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found", MessageManager.of("clan", args[2]));
            return;
        }

        if (baseClan.getId() == enemyClan.getId()) {
            sender.sendMessage(ColorUtils.colorize(plugin.getMessageManager().getPrefix()
                    + de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("&cEin Clan kann keinen Krieg gegen sich selbst führen.")));
            return;
        }

        ClanWar war = plugin.getWarManager().getWarBetween(baseClan.getId(), enemyClan.getId());
        if (war == null || !war.isActive()) {
            plugin.getMessageManager().send(sender, "admin.war-not-found",
                    MessageManager.of("clan", baseClan.getColoredName(), "enemy", enemyClan.getColoredName()));
            return;
        }

        boolean success = plugin.getWarManager().deleteWar(baseClan.getId(), enemyClan.getId());
        if (success) {
            plugin.getMessageManager().send(sender, "admin.war-deleted",
                    MessageManager.of("clan", baseClan.getColoredName(), "enemy", enemyClan.getColoredName()));
        } else {
            plugin.getMessageManager().send(sender, "admin.war-not-found",
                    MessageManager.of("clan", baseClan.getColoredName(), "enemy", enemyClan.getColoredName()));
        }
    }

    private void handleSetLevel(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.setlevel")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin setlevel <clanname> <level>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[1]));
            return;
        }

        int level;
        try {
            level = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin setlevel <clanname> <level>"));
            return;
        }

        if (level < 1 || level > plugin.getLevelManager().getMaxLevel()) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin setlevel <clanname> <1-" + plugin.getLevelManager().getMaxLevel() + ">"));
            return;
        }

        int oldLevel = clan.getLevel();
        clan.setLevel(level);

        int newChestSize = plugin.getLevelManager().getChestSize(level);
        if (clan.getChestSize() < newChestSize) {
            clan.resizeChest(newChestSize);
        }

        plugin.getClanManager().updateClanInDatabase(clan);
        if (plugin.getActivityLogManager() != null) {
            UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : null;
            plugin.getActivityLogManager().logOther(clan.getId(), actorUuid, sender.getName(),
                    "CLAN_LEVEL_UP", "Admin setzte Clan-Level: " + oldLevel + " → " + level);
        }

        plugin.getMessageManager().send(sender, "admin.level-set",
                MessageManager.of("clan", clan.getColoredName(), "level", String.valueOf(level)));
    }

    private void handleSetLeader(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.setleader")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin setleader <clanname> <spieler>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[1]));
            return;
        }

        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            target = Bukkit.getPlayer(args[2]);
        }
        UUID targetUuid = resolveNonBlockingUuid(args[2], target, clan);
        String targetName = target != null ? target.getName() : args[2];

        ClanMember member = targetUuid != null ? clan.getMember(targetUuid) : null;
        if (member == null) {
            plugin.getMessageManager().send(sender, "clan.target-not-in-your-clan",
                    MessageManager.of("player", targetName));
            return;
        }

        UUID adminUuid = sender instanceof Player p ? p.getUniqueId() : null;
        boolean success = plugin.getClanManager().transferLeadership(clan, targetUuid, adminUuid, "Admin " + sender.getName());
        if (!success) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        plugin.getMessageManager().send(sender, "admin.leader-set",
                MessageManager.of("player", targetName, "clan", clan.getColoredName()));

        if (target != null) {
            plugin.getMessageManager().send(target, "rank.rank-changed",
                    MessageManager.of("rank", "Leader"));
        }
    }

    private void handleChest(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.chest")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (!(sender instanceof Player player)) {
            plugin.getMessageManager().sendRaw(sender, "general.player-only");
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin chest <clanname>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[1]));
            return;
        }

        new ClanChestGUI(plugin, player, clan, true).open();
        plugin.getMessageManager().send(player, "admin.chest-opened",
                MessageManager.of("clan", clan.getColoredName()));
    }

    private void handlePoints(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.points")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        String usage = "/clanadmin points <set|take|give> <clan> <amount>";
        String action = args.length > 1 ? args[1].toLowerCase() : "";
        if (args.length < 4 || !List.of("set", "take", "give").contains(action)) {
            plugin.getMessageManager().send(sender, "general.invalid-usage", MessageManager.of("usage", usage));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[2]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found", MessageManager.of("clan", args[2]));
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            amount = -1;
        }
        if (amount < 0) {
            plugin.getMessageManager().send(sender, "general.invalid-usage", MessageManager.of("usage", usage));
            return;
        }

        int newPoints = switch (action) {
            case "set" -> amount;
            case "take" -> Math.max(0, clan.getPoints() - amount);
            default -> clan.getPoints() + amount;
        };
        clan.setPoints(newPoints);
        plugin.getClanManager().updateClanInDatabase(clan);
        plugin.getClanManager().checkAndApplyLevelUp(clan);

        plugin.getMessageManager().send(sender, "admin.points-" + action,
                MessageManager.of("points", String.valueOf(amount), "clan", clan.getColoredName(),
                        "total", String.valueOf(clan.getPoints())));
    }

    private void handleInfo(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.info")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin info <clan|player> <clanname|spieler>"));
            return;
        }

        String mode = args[1].toLowerCase();
        Clan clan;

        if (mode.equals("clan")) {
            clan = plugin.getClanManager().getClan(args[2]);
            if (clan == null) {
                plugin.getMessageManager().send(sender, "clan.not-found",
                        MessageManager.of("clan", args[2]));
                return;
            }
        } else if (mode.equals("player")) {
            Player target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                target = Bukkit.getPlayer(args[2]);
            }
            UUID targetUuid = resolveNonBlockingUuid(args[2], target, null);
            String targetName = target != null ? target.getName() : args[2];

            clan = targetUuid != null ? plugin.getClanManager().getClanByPlayer(targetUuid) : null;
            if (clan == null) {
                plugin.getMessageManager().send(sender, "clan.target-not-in-clan",
                        MessageManager.of("player", targetName));
                return;
            }
        } else {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin info <clan|player> <clanname|spieler>"));
            return;
        }

        sendClanInfo(sender, clan);
    }

    private void sendClanInfo(CommandSender sender, Clan clan) {
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&8&m----------&8[ &6Clan-Info: " + clan.getColoredName() + " &8]&m----------"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7ID: &e" + clan.getId()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Name: " + clan.getColoredName()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Suffix: &r" + (clan.getSuffix().isEmpty() ? "&8Keiner" : clan.getColoredSuffix())));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Level: &e" + clan.getLevel()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Punkte: &e" + clan.getPoints()));

        EconomyManager eco = plugin.getEconomyManager();
        String formattedBalance = eco != null
                ? eco.format(clan.getBalance())
                : String.format(Locale.GERMANY, "%,.2f $", clan.getBalance());
        String bankColor = clan.isInDebt() ? "&c" : "&e";
        String debtNote = clan.isInDebt() ? " &8(&cSchulden&8)" : "";
        sender.sendMessage(ColorUtils.colorize("&7Clankasse: " + bankColor + formattedBalance + debtNote));

        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Mitglieder: &e" + clan.getMemberCount()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Online: &a" + clan.getOnlineMembers().size()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Beitrittsart: &e" + clan.getJoinType().name()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Clan-PvP: " + (clan.isClanPvpEnabled() ? "&cAktiviert" : "&aDeaktiviert")
                + " &8| &7Allianz-PvP: " + (clan.isAllyPvpEnabled() ? "&eAktiviert" : "&aDeaktiviert")));

        ClanMember leader = clan.getMember(clan.getLeaderUuid());
        String leaderName = leader != null ? leader.getName() : "Unbekannt";
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Leader: &e" + leaderName));

        List<String> allyNames = clan.getAllies().stream()
                .map(id -> plugin.getClanManager().getClan(id))
                .filter(Objects::nonNull)
                .map(Clan::getColoredName)
                .collect(Collectors.toList());
        if (allyNames.isEmpty()) {
            sender.sendMessage(ColorUtils.colorize("&7Allianzen: &e" + clan.getAllies().size()));
        } else {
            sender.sendMessage(ColorUtils.colorize("&7Allianzen: &e" + allyNames.size()
                    + " &8(&r" + String.join("&7, &r", allyNames) + "&8)"));
        }

        List<String> warEnemies = clan.getActiveWars().stream()
                .map(id -> plugin.getClanManager().getClan(id))
                .filter(Objects::nonNull)
                .map(enemy -> {
                    ClanWar war = plugin.getWarManager().getWarBetween(clan.getId(), enemy.getId());
                    if (war != null) {
                        int ownKills = war.isAttacker(clan.getId()) ? war.getTotalAttackerKills() : war.getTotalDefenderKills();
                        int enemyKills = war.isAttacker(clan.getId()) ? war.getTotalDefenderKills() : war.getTotalAttackerKills();
                        String phase = war.isInPreparation() ? " &7[Vorbereitung]" : "";
                        return enemy.getColoredName() + " &8(&a" + ownKills + "&7:&c" + enemyKills + "&8)" + phase;
                    }
                    return enemy.getColoredName();
                })
                .collect(Collectors.toList());
        if (warEnemies.isEmpty()) {
            sender.sendMessage(ColorUtils.colorize("&7Aktive Kriege: &c" + clan.getActiveWars().size()));
        } else {
            sender.sendMessage(ColorUtils.colorize("&7Aktive Kriege: &c" + warEnemies.size()
                    + " &8(&7gegen: &r" + String.join("&7, &r", warEnemies) + "&8)"));
        }
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Homes: &e" + clan.getHomeCount()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Warps: &e" + clan.getWarpCount()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Ränge: &e" + clan.getRanks().size()));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&7Mitglieder &8(&e" + clan.getMemberCount() + "&8):"));
        java.util.List<ClanMember> sortedMembers = new java.util.ArrayList<>(clan.getMembers().values());
        sortedMembers.sort(java.util.Comparator.comparingInt((ClanMember m) -> {
            ClanRank r = clan.getRank(m.getRankId());
            return r != null ? -r.getPriority() : 0;
        }).thenComparing(ClanMember::getName, String.CASE_INSENSITIVE_ORDER));
        for (ClanMember m : sortedMembers) {
            boolean online = m.isOnline();
            ClanRank rank = clan.getRank(m.getRankId());
            String rankName = rank != null ? rank.getName() : "Mitglied";
            String status = online ? "&a●" : "&7○";
            sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("  " + status + " &e" + m.getName() + " &8(&7" + rankName + "&8)"));
        }
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&8&m-----------------------------------------"));
    }

    private void handleForceJoin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.bypass")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin forcejoin <spieler> <clanname>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            plugin.getMessageManager().send(sender, "general.player-not-found",
                    MessageManager.of("player", args[1]));
            return;
        }

        if (plugin.getClanManager().isInClan(target)) {
            plugin.getMessageManager().send(sender, "clan.target-already-in-clan");
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[2]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[2]));
            return;
        }

        ClanRank lowestRank = clan.getLowestRank();
        plugin.getClanManager().addMember(clan, target, lowestRank);

        plugin.getMessageManager().send(target, "clan.joined",
                MessageManager.of("clan", clan.getColoredName()));

        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(
                "&a" + target.getName() + " wurde dem Clan " + clan.getColoredName() + " &ahinzugefügt."));
    }

    private void handleForceLeave(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.bypass")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin forceleave <spieler>"));
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            target = Bukkit.getPlayer(args[1]);
        }
        UUID targetUuid = resolveNonBlockingUuid(args[1], target, null);
        String targetName = target != null ? target.getName() : args[1];

        Clan clan = targetUuid != null ? plugin.getClanManager().getClanByPlayer(targetUuid) : null;
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-in-clan");
            return;
        }

        String clanName = clan.getColoredName();
        plugin.getClanManager().removeMember(clan, targetUuid, false);
        if (plugin.getActivityLogManager() != null) {
            UUID adminUuid = sender instanceof Player p ? p.getUniqueId() : null;
            plugin.getActivityLogManager().logMember(clan.getId(), adminUuid, sender.getName(),
                    "MEMBER_KICK", "Admin " + sender.getName() + " hat " + targetName + " aus dem Clan entfernt");
        }

        if (target != null) {
            plugin.getMessageManager().send(target, "clan.left",
                    MessageManager.of("clan", clanName));
        }

        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(
                "&a" + targetName + " wurde aus dem Clan " + clanName + " &aentfernt."));
    }

    private void handleList(CommandSender sender) {
        if (!sender.hasPermission("clansystem.admin.list")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        Collection<Clan> clans = plugin.getClanManager().getAllClans();

        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&8&m----------&8[ &6Alle Clans (" + clans.size() + ") &8]&m----------"));

        for (Clan clan : clans) {
            sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize(
                    "&8- " + clan.getColoredName() + " &8| &7Level: &e" + clan.getLevel() +
                            " &8| &7Mitglieder: &e" + clan.getMemberCount() +
                            " &8| &7Punkte: &e" + clan.getPoints()));
        }

        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&8&m-----------------------------------------"));
    }

    private void handleSettings(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.settings")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (!(sender instanceof Player player)) {
            plugin.getMessageManager().sendRaw(sender, "general.player-only");
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin settings <clanname>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[1]));
            return;
        }

        new ClanSettingsGUI(plugin, player, clan, true).open();
        plugin.getMessageManager().send(player, "admin.settings-opened",
                MessageManager.of("clan", clan.getColoredName()));
    }

    private void handleBold(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.bold")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin bold <clanname> <true|false>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[1]));
            return;
        }

        boolean bold;
        if (args[2].equalsIgnoreCase("true")) {
            bold = true;
        } else if (args[2].equalsIgnoreCase("false")) {
            bold = false;
        } else {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin bold <clanname> <true|false>"));
            return;
        }

        clan.setSuffix(ColorUtils.setBold(clan.getSuffix(), bold));
        plugin.getClanManager().updateClanInDatabase(clan);
        if (plugin.getActivityLogManager() != null) {
            UUID adminUuid = sender instanceof Player p ? p.getUniqueId() : null;
            plugin.getActivityLogManager().logSettings(clan.getId(), adminUuid, sender.getName(),
                    "SETTING_SUFFIX", "Admin setzte Suffix-Fettschrift: " + (bold ? "An" : "Aus"));
        }

        String suffixDisplay = clan.getSuffix().isEmpty() ? "&8Keiner" : clan.getColoredSuffix();

        plugin.getMessageManager().send(sender, bold ? "admin.bold-enabled" : "admin.bold-disabled",
                MessageManager.of("clan", clan.getColoredName(), "suffix", suffixDisplay));
    }

    private void handleHome(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.home")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (!(sender instanceof Player player)) {
            plugin.getMessageManager().sendRaw(sender, "general.player-only");
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin home <clanname>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[1]));
            return;
        }

        if (clan.getHomes().isEmpty()) {
            plugin.getMessageManager().send(sender, "admin.home-not-found",
                    MessageManager.of("clan", clan.getColoredName()));
            return;
        }

        de.Z7534.ztone.clansystem.models.ClanHome home = clan.getHome("home");
        if (home == null) {
            home = clan.getHomes().values().iterator().next();
        }

        org.bukkit.Location location = home.getLocation();
        if (location == null) {
            plugin.getMessageManager().send(sender, "admin.home-not-found",
                    MessageManager.of("clan", clan.getColoredName()));
            return;
        }

        player.teleport(location);
        plugin.getMessageManager().send(player, "admin.home-teleported",
                MessageManager.of("clan", clan.getColoredName(), "name", home.getName()));
    }

    private void handleWarp(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.warp")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin warp <clanname> <list|warpname>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[1]));
            return;
        }

        String target = args[2];

        if (target.equalsIgnoreCase("list")) {
            Collection<de.Z7534.ztone.clansystem.models.ClanWarp> warps = clan.getWarps().values();

            sender.sendMessage(ColorUtils.colorize("&8&m----------&8[ &6Warps: " + clan.getColoredName() + " &8]&m----------"));
            if (warps.isEmpty()) {
                sender.sendMessage(ColorUtils.colorize("&7Dieser Clan hat keine Warps gesetzt."));
            } else {
                for (de.Z7534.ztone.clansystem.models.ClanWarp warp : warps) {
                    sender.sendMessage(ColorUtils.colorize("&8- &d" + warp.getName()
                            + " &8| &7Welt: &e" + warp.getWorldName()
                            + " &8| &7Für Allianzen: " + (warp.isVisibleToAllies() ? "&aJa" : "&cNein")));
                }
            }
            sender.sendMessage(ColorUtils.colorize("&8&m-----------------------------------------"));
            return;
        }

        if (!(sender instanceof Player player)) {
            plugin.getMessageManager().sendRaw(sender, "general.player-only");
            return;
        }

        de.Z7534.ztone.clansystem.models.ClanWarp warp = clan.getWarp(target);
        if (warp == null) {
            plugin.getMessageManager().send(sender, "admin.warp-not-found",
                    MessageManager.of("clan", clan.getColoredName(), "name", target));
            return;
        }

        org.bukkit.Location location = warp.getLocation();
        if (location == null) {
            plugin.getMessageManager().send(sender, "admin.warp-not-found",
                    MessageManager.of("clan", clan.getColoredName(), "name", target));
            return;
        }

        player.teleport(location);
        plugin.getMessageManager().send(player, "admin.warp-teleported",
                MessageManager.of("clan", clan.getColoredName(), "name", warp.getName()));
    }

    private void handlePromote(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.promote") && !sender.hasPermission("clansystem.admin")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin promote <spieler> [clan]"));
            return;
        }

        String targetName = args[1];
        Player targetPlayer = Bukkit.getPlayerExact(targetName);
        if (targetPlayer == null) {
            targetPlayer = Bukkit.getPlayer(targetName);
        }
        String resolvedName = targetPlayer != null ? targetPlayer.getName() : targetName;

        Clan clan;
        UUID targetUuid;
        if (args.length >= 3) {
            clan = plugin.getClanManager().getClan(args[2]);
            if (clan == null) {
                plugin.getMessageManager().send(sender, "clan.not-found",
                        MessageManager.of("clan", args[2]));
                return;
            }
            targetUuid = resolveNonBlockingUuid(targetName, targetPlayer, clan);
        } else {
            targetUuid = resolveNonBlockingUuid(targetName, targetPlayer, null);
            clan = targetUuid != null ? plugin.getClanManager().getClanByPlayer(targetUuid) : null;
            if (clan == null) {
                plugin.getMessageManager().send(sender, "clan.target-not-in-clan",
                        MessageManager.of("player", resolvedName));
                return;
            }
        }

        ClanMember targetMember = targetUuid != null ? clan.getMember(targetUuid) : null;
        if (targetMember == null) {
            plugin.getMessageManager().send(sender, "clan.target-not-in-your-clan",
                    MessageManager.of("player", resolvedName));
            return;
        }

        if (clan.isLeader(targetUuid) || targetMember.isLeader()) {
            plugin.getMessageManager().send(sender, "admin.promote-leader");
            return;
        }

        List<ClanRank> sortedRanks = clan.getSortedRanks();
        ClanRank currentRank = targetMember.getRank();
        ClanRank nextRank = null;

        for (int i = 0; i < sortedRanks.size() - 1; i++) {
            if (sortedRanks.get(i + 1).equals(currentRank)) {
                nextRank = sortedRanks.get(i);
                break;
            }
        }

        if (nextRank == null) {
            plugin.getMessageManager().send(sender, "admin.promote-highest", MessageManager.of("player", resolvedName, "rank", (currentRank != null ? currentRank.getName() : "Co. Owner")));
            return;
        }

        String oldRankName = currentRank != null ? currentRank.getName() : "Keiner";
        targetMember.setRank(nextRank);
        plugin.getDatabaseManager().updateMember(targetMember);
        if (plugin.getActivityLogManager() != null) {
            UUID adminUuid = sender instanceof Player p ? p.getUniqueId() : null;
            plugin.getActivityLogManager().logRank(clan.getId(), adminUuid, sender.getName(),
                    "MEMBER_PROMOTE", "Admin beförderte " + resolvedName + ": " + oldRankName + " → " + nextRank.getName());
        }
        if (plugin.getWarManager() != null) {
            plugin.getWarManager().syncParticipantIfEligible(clan, targetMember.getUuid());
        }

        plugin.getMessageManager().send(sender, "admin.promote-success", MessageManager.of("player", resolvedName, "clan", clan.getName(), "rank", nextRank.getName()));

        if (targetPlayer != null) {
            plugin.getMessageManager().send(targetPlayer, "rank.rank-changed",
                    MessageManager.of("rank", nextRank.getName()));
        }
    }

    private void handleDemote(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.demote") && !sender.hasPermission("clansystem.admin")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin demote <spieler> [clan]"));
            return;
        }

        String targetName = args[1];
        Player targetPlayer = Bukkit.getPlayerExact(targetName);
        if (targetPlayer == null) {
            targetPlayer = Bukkit.getPlayer(targetName);
        }
        String resolvedName = targetPlayer != null ? targetPlayer.getName() : targetName;

        Clan clan;
        UUID targetUuid;
        if (args.length >= 3) {
            clan = plugin.getClanManager().getClan(args[2]);
            if (clan == null) {
                plugin.getMessageManager().send(sender, "clan.not-found",
                        MessageManager.of("clan", args[2]));
                return;
            }
            targetUuid = resolveNonBlockingUuid(targetName, targetPlayer, clan);
        } else {
            targetUuid = resolveNonBlockingUuid(targetName, targetPlayer, null);
            clan = targetUuid != null ? plugin.getClanManager().getClanByPlayer(targetUuid) : null;
            if (clan == null) {
                plugin.getMessageManager().send(sender, "clan.target-not-in-clan",
                        MessageManager.of("player", resolvedName));
                return;
            }
        }

        ClanMember targetMember = targetUuid != null ? clan.getMember(targetUuid) : null;
        if (targetMember == null) {
            plugin.getMessageManager().send(sender, "clan.target-not-in-your-clan",
                    MessageManager.of("player", resolvedName));
            return;
        }

        if (clan.isLeader(targetUuid) || targetMember.isLeader()) {
            plugin.getMessageManager().send(sender, "admin.demote-leader");
            return;
        }

        List<ClanRank> sortedRanks = clan.getSortedRanks();
        ClanRank currentRank = targetMember.getRank();
        ClanRank prevRank = null;

        for (int i = 1; i < sortedRanks.size(); i++) {
            if (sortedRanks.get(i - 1).equals(currentRank)) {
                prevRank = sortedRanks.get(i);
                break;
            }
        }

        if (prevRank == null) {
            plugin.getMessageManager().send(sender, "admin.demote-lowest", MessageManager.of("player", resolvedName, "rank", (currentRank != null ? currentRank.getName() : "Member")));
            return;
        }

        String oldRankName = currentRank != null ? currentRank.getName() : "Keiner";
        targetMember.setRank(prevRank);
        plugin.getDatabaseManager().updateMember(targetMember);
        if (plugin.getActivityLogManager() != null) {
            UUID adminUuid = sender instanceof Player p ? p.getUniqueId() : null;
            plugin.getActivityLogManager().logRank(clan.getId(), adminUuid, sender.getName(),
                    "MEMBER_DEMOTE", "Admin degradierte " + resolvedName + ": " + oldRankName + " → " + prevRank.getName());
        }
        if (plugin.getWarManager() != null) {
            plugin.getWarManager().syncParticipantIfEligible(clan, targetMember.getUuid());
        }

        plugin.getMessageManager().send(sender, "admin.demote-success", MessageManager.of("player", resolvedName, "clan", clan.getName(), "rank", prevRank.getName()));

        if (targetPlayer != null) {
            plugin.getMessageManager().send(targetPlayer, "rank.rank-changed",
                    MessageManager.of("rank", prevRank.getName()));
        }
    }

    private void handleTaxes(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.taxes") && !sender.hasPermission("clansystem.admin")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (args.length < 2 || args[1].equalsIgnoreCase("info")) {
            long lastRun = plugin.getDatabaseManager().getLastTaxRun();
            long nextRun = plugin.getTaxManager() != null ? plugin.getTaxManager().getNextTaxRunTimestamp() : 0L;
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm");
            String lastRunStr = lastRun > 0 ? sdf.format(new java.util.Date(lastRun)) : "Noch nie";
            String nextRunStr = nextRun > 0 ? sdf.format(new java.util.Date(nextRun)) : "Unbekannt";

            plugin.getMessageManager().send(sender, "admin.taxes.taxes-info",
                    MessageManager.of(
                            "enabled", plugin.getConfigManager().isTaxesEnabled() ? "&aAktiviert" : "&cDeaktiviert",
                            "interval", String.valueOf(plugin.getConfigManager().getTaxesIntervalDays()),
                            "grace", String.valueOf(plugin.getConfigManager().getTaxesGracePeriodDays()),
                            "last_run", lastRunStr,
                            "next_run", nextRunStr
                    ));
            return;
        }

        if (args[1].equalsIgnoreCase("run")) {
            if (plugin.getTaxManager() == null) {
                plugin.getMessageManager().send(sender, "admin.taxes-disabled");
                return;
            }
            plugin.getTaxManager().collectTaxes(sender);
            return;
        }

        if (args[1].equalsIgnoreCase("setlevelbase")) {
            if (args.length < 4) {
                plugin.getMessageManager().send(sender, "general.invalid-usage",
                        MessageManager.of("usage", "/clanadmin taxes setlevelbase <level> <betrag>"));
                return;
            }
            int level;
            try {
                level = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                plugin.getMessageManager().send(sender, "general.invalid-usage",
                        MessageManager.of("usage", "/clanadmin taxes setlevelbase <level> <betrag>"));
                return;
            }
            Double parsed = EconomyManager.parseAmount(args[3]);
            if (parsed == null || parsed < 0) {
                plugin.getMessageManager().send(sender, "bank.invalid-amount");
                return;
            }
            if (parsed > ClanTaxManager.MAX_TAX_LIMIT) {
                plugin.getMessageManager().send(sender, "clan.taxes.limit-exceeded",
                        MessageManager.of("max", "300.000.000 $"));
                return;
            }
            plugin.getConfigManager().setLevelBaseTax(level, parsed);
            EconomyManager eco = plugin.getEconomyManager();
            String formatted = eco != null ? eco.format(parsed) : String.format(Locale.GERMANY, "%,.2f $", parsed);
            sender.sendMessage(ColorUtils.colorize(plugin.getMessageManager().getPrefix()
                    + de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps("&aBasis-Steuer für Level &e" + level + " &aauf &e" + formatted + " &agesetzt.")));
            return;
        }

        plugin.getMessageManager().send(sender, "general.invalid-usage",
                MessageManager.of("usage", "/clanadmin taxes [run|info|setlevelbase]"));
    }

    private void handleBank(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.bank")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }

        if (!plugin.getConfigManager().isClankasseEnabled()) {
            plugin.getMessageManager().send(sender, "bank.not-available");
            return;
        }

        if (args.length < 4) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin bank <set|take|give> <clan> <betrag>"));
            return;
        }

        String action = args[1].toLowerCase();
        if (!action.equals("set") && !action.equals("take") && !action.equals("give")) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin bank <set|take|give> <clan> <betrag>"));
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[2]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found",
                    MessageManager.of("clan", args[2]));
            return;
        }

        String amountInput = args[3];
        Double parsed;
        boolean negativeSet = false;
        if (action.equals("set") && amountInput.startsWith("-")) {
            negativeSet = true;
            parsed = EconomyManager.parseAmount(amountInput.substring(1));
        } else {
            parsed = EconomyManager.parseAmount(amountInput);
        }

        if (parsed == null || (!action.equals("set") && parsed <= 0)) {
            plugin.getMessageManager().send(sender, "bank.invalid-amount");
            return;
        }

        double amount = negativeSet ? -parsed : parsed;
        boolean wasInDebt = clan.isInDebt();

        double newBalance;
        ClanBankTransaction.Type txType;
        switch (action) {
            case "set" -> {
                newBalance = amount;
                txType = ClanBankTransaction.Type.ADMIN_SET;
            }
            case "give" -> {
                newBalance = clan.getBalance() + amount;
                txType = ClanBankTransaction.Type.ADMIN_GIVE;
            }
            case "take" -> {
                newBalance = clan.getBalance() - amount;
                txType = ClanBankTransaction.Type.ADMIN_TAKE;
            }
            default -> {
                return;
            }
        }

        newBalance = Math.round(newBalance * 100.0) / 100.0;
        if (newBalance == 0.0) {
            newBalance = 0.0;
        }
        clan.setBalance(newBalance);
        plugin.getClanManager().updateClanInDatabase(clan);

        UUID actorUuid = (sender instanceof Player p) ? p.getUniqueId() : new UUID(0L, 0L);
        String actorName = (sender instanceof Player p) ? p.getName() : "Konsole";
        ClanBankTransaction tx = new ClanBankTransaction(
                clan.getId(),
                actorUuid,
                actorName,
                txType,
                amount,
                System.currentTimeMillis()
        );
        plugin.getDatabaseManager().logBankTransaction(tx);

        EconomyManager eco = plugin.getEconomyManager();
        String formattedAmount = eco != null
                ? eco.format(Math.abs(amount))
                : String.format(Locale.GERMANY, "%,.2f $", Math.abs(amount));
        String formattedBalance = eco != null
                ? eco.format(clan.getBalance())
                : String.format(Locale.GERMANY, "%,.2f $", clan.getBalance());

        switch (action) {
            case "set" -> plugin.getMessageManager().send(sender, "admin.bank-set",
                    MessageManager.of("clan", clan.getColoredName(), "balance", formattedBalance));
            case "give" -> plugin.getMessageManager().send(sender, "admin.bank-give",
                    MessageManager.of("clan", clan.getColoredName(), "amount", formattedAmount, "balance", formattedBalance));
            case "take" -> plugin.getMessageManager().send(sender, "admin.bank-take",
                    MessageManager.of("clan", clan.getColoredName(), "amount", formattedAmount, "balance", formattedBalance));
        }

        if (wasInDebt && !clan.isInDebt()) {
            clan.broadcastMessage(plugin.getMessageManager().get("clan.debt-cleared"));
        } else if (!wasInDebt && clan.isInDebt()) {
            String debtFormatted = String.format(Locale.GERMANY, "%,.2f", clan.getDebt());
            clan.broadcastMessage(plugin.getMessageManager().get("war.debt-warning",
                    MessageManager.of("debt", debtFormatted)));
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&8&m----------&8[ &6Clan-Admin &8]&m----------"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin reload &8- &7Konfiguration neu laden"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin war <clan> <gegner> delete &8- &7Clankrieg restlos löschen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin delete <clan> &8- &7Clan löschen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin setlevel <clan> <level> &8- &7Level setzen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin setleader <clan> <spieler> &8- &7Leader setzen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin chest <clan> &8- &7Truhe öffnen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin points <set|take|give> <clan> <amount> &8- &7Punkte verwalten"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin info <clan|player> <clan|spieler> &8- &7Clan-Info anzeigen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin forcejoin <spieler> <clan> &8- &7Spieler in Clan zwingen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin forceleave <spieler> &8- &7Spieler aus Clan entfernen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin list &8- &7Alle Clans auflisten"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin settings <clan> &8- &7Clan-Einstellungen öffnen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin bold <clan> <true|false> &8- &7Suffix fett schalten"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin home <clan> &8- &7Zum Home des Clans teleportieren"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin warp <clan> <list|warp> &8- &7Zu einem Clan-Warp teleportieren"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin promote <spieler> [clan] &8- &7Spieler im Clan befördern"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin demote <spieler> [clan] &8- &7Spieler im Clan degradieren"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin bank <set|take|give> <clan> <betrag> &8- &7Clankasse verwalten"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin log <clan> &8- &7Aktivitäts-Log eines Clans einsehen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin cooldown <info|clear> <spieler> &8- &7Leave-Cooldown prüfen/zurücksetzen"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&e/clanadmin inactivity <exempt|unexempt|list|info|reset|cleanup|restore> &8- &740-Tage-Inaktivitäts-Cleanup & Schutz"));
        sender.sendMessage(de.Z7534.ztone.clansystem.utils.ColorUtils.colorize("&8&m---------------------------------"));
    }

    private void handleInactivity(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin.inactivity") && !sender.hasPermission("clansystem.admin")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }
        var mgr = plugin.getClanInactivityManager();
        if (mgr == null) {
            return;
        }
        String prefix = plugin.getMessageManager().getPrefix();
        java.util.function.Consumer<String> msg = text -> sender.sendMessage(
                ColorUtils.colorize(prefix + de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps(text)));
        java.util.function.Consumer<String> line = text -> sender.sendMessage(
                ColorUtils.colorize(de.Z7534.ztone.util.SmallCapsUtil.toSmallCaps(text)));

        if (args.length < 2) {
            msg.accept("&7Verwendung: &e/clanadmin inactivity <exempt|unexempt|list|info|reset|cleanup|restore>");
            return;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "exempt", "unexempt" -> {
                if (args.length < 3) {
                    msg.accept("&cVerwendung: &e/clanadmin inactivity " + action + " <clan>" + (action.equals("exempt") ? " [on|off]" : ""));
                    return;
                }
                Clan clan = plugin.getClanManager().getClan(args[2]);
                if (clan == null) {
                    plugin.getMessageManager().send(sender, "clan.not-found", MessageManager.of("clan", args[2]));
                    return;
                }
                boolean newState;
                if (action.equals("unexempt")) {
                    newState = false;
                } else if (args.length >= 4) {
                    if (args[3].equalsIgnoreCase("on") || args[3].equalsIgnoreCase("true")) {
                        newState = true;
                    } else if (args[3].equalsIgnoreCase("off") || args[3].equalsIgnoreCase("false")) {
                        newState = false;
                    } else {
                        msg.accept("&cVerwendung: &e/clanadmin inactivity exempt <clan> [on|off]");
                        return;
                    }
                } else {
                    newState = !clan.isInactivityExempt();
                }

                clan.setInactivityExempt(newState);
                plugin.getClanManager().updateClanInDatabase(clan);
                if (plugin.getActivityLogManager() != null) {
                    UUID adminUuid = sender instanceof Player p ? p.getUniqueId() : null;
                    plugin.getActivityLogManager().logSettings(clan.getId(), adminUuid, sender.getName(),
                            "SETTING_INACTIVITY_EXEMPT", "Inaktivitäts-Schutz " + (newState ? "aktiviert" : "deaktiviert"));
                }
                if (newState) {
                    msg.accept("&aInaktivitäts-Schutz für Clan &e" + clan.getName()
                            + " &aaktiviert! Dieser Clan wird bei Inaktivität nicht gelöscht.");
                } else {
                    msg.accept("&eInaktivitäts-Schutz für Clan &f" + clan.getName()
                            + " &edeaktiviert. Es gilt wieder die " + plugin.getConfigManager().getClanInactivityCleanupDays() + "-Tage-Regel.");
                }
            }
            case "list" -> {
                List<Clan> exempt = mgr.getExemptClans();
                if (exempt.isEmpty()) {
                    msg.accept("&7Aktuell sind keine Clans vom Inaktivitäts-Cleanup befreit.");
                    return;
                }
                msg.accept("&6Geschützte Clans (vom Cleanup befreit) &8(&e" + exempt.size() + "&8):");
                for (Clan c : exempt) {
                    var status = mgr.evaluateClanActivity(c);
                    String actStr = status.anyOnline()
                            ? "&aOnline"
                            : "&7alle mind. " + status.offlineDays() + " Tag(e) offline";
                    line.accept("&8 • &f" + c.getName() + " &8| &7Mitglieder: &e" + c.getMemberCount() + " &8| " + actStr);
                }
            }
            case "info" -> {
                if (args.length < 3) {
                    msg.accept("&cVerwendung: &e/clanadmin inactivity info <clan>");
                    return;
                }
                Clan clan = plugin.getClanManager().getClan(args[2]);
                if (clan == null) {
                    plugin.getMessageManager().send(sender, "clan.not-found", MessageManager.of("clan", args[2]));
                    return;
                }
                var status = mgr.evaluateClanActivity(clan);
                int limitDays = plugin.getConfigManager().getClanInactivityCleanupDays();
                long remainingDays = Math.max(0L, limitDays - status.offlineDays());

                msg.accept("&6Inaktivitäts-Status von Clan &e" + clan.getName() + "&6:");
                line.accept("&8 • &7Mitglieder: &f" + clan.getMemberCount());
                if (status.anyOnline()) {
                    line.accept("&8 • &7Aktivität: &aMitglied online (" + status.mostRecentMemberName() + ")");
                } else {
                    line.accept("&8 • &7Zuletzt aktiv: &f" + status.mostRecentMemberName()
                            + " &8(&e" + status.offlineDays() + " Tag(e) offline&8)");
                }
                line.accept("&8 • &7Schutz (Abmeldung): " + (clan.isInactivityExempt() ? "&aAktiv (geschützt)" : "&cInaktiv"));
                if (!status.anyOnline() && !clan.isInactivityExempt()) {
                    line.accept("&8 • &7Verbleibend bis Löschung: " + (remainingDays > 0 ? "&e" + remainingDays + " Tag(e)" : "&cFällig!"));
                }
            }
            case "reset" -> {
                if (args.length < 3) {
                    msg.accept("&cVerwendung: &e/clanadmin inactivity reset <clan>");
                    return;
                }
                Clan clan = plugin.getClanManager().getClan(args[2]);
                if (clan == null) {
                    plugin.getMessageManager().send(sender, "clan.not-found", MessageManager.of("clan", args[2]));
                    return;
                }
                mgr.resetClanActivity(clan);
                msg.accept("&aInaktivitäts-Timer für alle Mitglieder von Clan &e" + clan.getName() + " &awurde zurückgesetzt.");
            }
            case "cleanup" -> {
                int days = plugin.getConfigManager().getClanInactivityCleanupDays();
                boolean confirm = false;
                for (int i = 2; i < args.length; i++) {
                    if (args[i].equalsIgnoreCase("confirm")) {
                        confirm = true;
                    } else {
                        try {
                            days = Math.max(1, Integer.parseInt(args[i]));
                        } catch (NumberFormatException ex) {
                            msg.accept("&cUngültige Tagesanzahl: &f" + args[i]);
                            return;
                        }
                    }
                }
                if (!confirm) {
                    var candidates = mgr.findInactiveClans(days);
                    if (candidates.isEmpty()) {
                        msg.accept("&aKeine inaktiven Clans (alle Mitglieder >" + days + " Tage offline) gefunden.");
                        return;
                    }
                    msg.accept("&eVorschau: &f" + candidates.size() + " Clan(s) &e(alle Mitglieder >" + days + " Tage offline):");
                    EconomyManager eco = plugin.getEconomyManager();
                    int limit = Math.min(10, candidates.size());
                    for (int i = 0; i < limit; i++) {
                        var c = candidates.get(i);
                        double payout = de.Z7534.ztone.clansystem.managers.ClanInactivityManager.computePayoutAmount(c.clan().getBalance());
                        String bankNote = payout > 0.0
                                ? " &8| &7Kasse: &a" + (eco != null ? eco.format(payout) : String.format(Locale.GERMANY, "%,.2f $", payout))
                                        + " &7→ &f" + c.lastActiveMemberName()
                                : "";
                        line.accept("&8 • &f" + c.clan().getName() + " &8| &7Mitglieder: &e" + c.memberCount()
                                + " &8| &7zuletzt: &f" + c.lastActiveMemberName() + " &8(&e" + c.offlineDays() + "d&8)" + bankNote);
                    }
                    if (candidates.size() > limit) {
                        line.accept("&8 ... &7und " + (candidates.size() - limit) + " weitere Clans.");
                    }
                    msg.accept("&7Zum Ausführen: &e/clanadmin inactivity cleanup " + days + " confirm");
                    return;
                }
                var result = mgr.cleanupInactiveClans(days, sender.getName());
                if (result.deletedClans() == 0 && result.skippedPayoutErrors() == 0) {
                    msg.accept("&aKeine inaktiven Clans zum Entfernen gefunden.");
                } else {
                    EconomyManager eco = plugin.getEconomyManager();
                    String payoutInfo = result.totalPaidOut() > 0.0
                            ? " &8(&7Clankassen ausgezahlt: &a"
                                    + (eco != null ? eco.format(result.totalPaidOut()) : String.format(Locale.GERMANY, "%,.2f $", result.totalPaidOut()))
                                    + " &7aus &f" + result.paidOutClans() + " Clan(s)&8)"
                            : "";
                    msg.accept("&aCleanup abgeschlossen: &f" + result.deletedClans() + " inaktive(r) Clan(s) &aentfernt" + payoutInfo + ".");
                    if (result.skippedPayoutErrors() > 0) {
                        msg.accept("&eHinweis: &f" + result.skippedPayoutErrors()
                                + " Clan(s) &ewurden übersprungen, da die Clankasse nicht per Vault ausgezahlt werden konnte (siehe Konsole).");
                    }
                }
            }
            case "restore" -> {
                var res = mgr.restoreMissingClansFromBackups();
                if (res.restoredClans() == 0) {
                    msg.accept("&7Keine fehlenden Clans in den Backups (" + res.scannedBackups() + " Datei(en)) gefunden.");
                } else {
                    msg.accept("&aClan-Wiederherstellung abgeschlossen: &f" + res.restoredClans() + " Clan(s) &7("
                            + res.restoredMembers() + " Mitglieder) &aaus Backups wiederhergestellt.");
                }
            }
            default -> msg.accept("&7Verwendung: &e/clanadmin inactivity <exempt|unexempt|list|info|reset|cleanup|restore>");
        }
    }

    private void handleCooldown(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }
        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin cooldown <info|clear> <spieler>"));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        Player targetOnline = Bukkit.getPlayerExact(args[2]);
        if (targetOnline == null) {
            targetOnline = Bukkit.getPlayer(args[2]);
        }
        UUID targetUuid = resolveNonBlockingUuid(args[2], targetOnline, null);
        String resolvedName = targetOnline != null ? targetOnline.getName() : args[2];
        if (targetUuid == null) {
            plugin.getMessageManager().send(sender, "general.player-not-found", MessageManager.of("player", args[2]));
            return;
        }
        switch (action) {
            case "info" -> {
                long remaining = plugin.getClanManager().getLeaveCooldownRemainingSeconds(targetUuid);
                if (remaining > 0L) {
                    plugin.getMessageManager().send(sender, "admin.cooldown-info",
                            MessageManager.of("player", resolvedName, "time", MessageManager.formatTime(remaining)));
                } else {
                    plugin.getMessageManager().send(sender, "admin.cooldown-none",
                            MessageManager.of("player", resolvedName));
                }
            }
            case "clear" -> {
                plugin.getClanManager().clearLeaveCooldown(targetUuid);
                plugin.getMessageManager().send(sender, "admin.cooldown-cleared",
                        MessageManager.of("player", resolvedName));
            }
            default -> plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin cooldown <info|clear> <spieler>"));
        }
    }

    private void handleLog(CommandSender sender, String[] args) {
        if (!sender.hasPermission("clansystem.admin")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            plugin.getMessageManager().sendRaw(sender, "general.player-only");
            return;
        }
        if (args.length < 2) {
            plugin.getMessageManager().send(sender, "general.invalid-usage",
                    MessageManager.of("usage", "/clanadmin log <clanname>"));
            return;
        }
        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            plugin.getMessageManager().send(sender, "clan.not-found", MessageManager.of("clan", args[1]));
            return;
        }
        new de.Z7534.ztone.clansystem.gui.ClanLogGUI(plugin, player, clan, true).open();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("clansystem.admin")
                && !sender.hasPermission("clansystem.admin.war")
                && !sender.hasPermission("clansystem.admin.bank")
                && !sender.hasPermission("clansystem.admin.taxes")
                && !sender.hasPermission("clansystem.admin.inactivity")) {
            return Collections.emptyList();
        }

        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> subCommands = Arrays.asList(
                    "reload", "delete", "war", "setlevel", "setleader", "chest", "points",
                    "info", "forcejoin", "forceleave", "list", "settings", "bold",
                    "home", "warp", "promote", "demote", "taxes", "bank", "inactivity", "cooldown", "log"
            );
            String input = args[0].toLowerCase();
            completions = subCommands.stream()
                    .filter(s -> s.startsWith(input))
                    .collect(Collectors.toList());
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            String input = args[1].toLowerCase();

            switch (subCommand) {
                case "taxes" -> {
                    completions = Arrays.asList("run", "info", "setlevelbase").stream()
                            .filter(s -> s.startsWith(input))
                            .collect(Collectors.toList());
                }
                case "inactivity" -> {
                    completions = Arrays.asList("exempt", "unexempt", "list", "info", "reset", "cleanup", "restore").stream()
                            .filter(s -> s.startsWith(input))
                            .collect(Collectors.toList());
                }
                case "bank", "points" -> {
                    completions = Arrays.asList("set", "take", "give").stream()
                            .filter(s -> s.startsWith(input))
                            .collect(Collectors.toList());
                }
                case "war" -> {
                    completions = plugin.getClanManager().getAllClans().stream()
                            .map(Clan::getName)
                            .filter(n -> n.toLowerCase().startsWith(input))
                            .collect(Collectors.toList());
                }
                case "cooldown" -> {
                    completions = Arrays.asList("info", "clear").stream()
                            .filter(s -> s.startsWith(input))
                            .collect(Collectors.toList());
                }
                case "delete", "setlevel", "setleader", "chest", "settings", "bold", "home", "warp", "log" -> {
                    completions = plugin.getClanManager().getAllClans().stream()
                            .map(Clan::getName)
                            .filter(n -> n.toLowerCase().startsWith(input))
                            .collect(Collectors.toList());
                }
                case "info" -> {
                    completions = Arrays.asList("clan", "player").stream()
                            .filter(s -> s.startsWith(input))
                            .collect(Collectors.toList());
                }
                case "forcejoin", "forceleave", "promote", "demote" -> {

                    completions = Arrays.stream(Bukkit.getOfflinePlayers())
                            .map(OfflinePlayer::getName)
                            .filter(java.util.Objects::nonNull)
                            .filter(n -> n.toLowerCase().startsWith(input))
                            .collect(Collectors.toList());
                }
            }
        } else if (args.length == 3) {
            String subCommand = args[0].toLowerCase();
            String input = args[2].toLowerCase();

            switch (subCommand) {
                case "taxes" -> {
                    if (args[1].equalsIgnoreCase("setlevelbase")) {
                        for (int i = 1; i <= plugin.getLevelManager().getMaxLevel(); i++) {
                            String level = String.valueOf(i);
                            if (level.startsWith(input)) {
                                completions.add(level);
                            }
                        }
                    }
                }
                case "cooldown" -> {
                    completions = Arrays.stream(Bukkit.getOfflinePlayers())
                            .map(OfflinePlayer::getName)
                            .filter(java.util.Objects::nonNull)
                            .filter(n -> n.toLowerCase().startsWith(input))
                            .collect(Collectors.toList());
                }
                case "bank", "points" -> {
                    completions = plugin.getClanManager().getAllClans().stream()
                            .map(Clan::getName)
                            .filter(n -> n.toLowerCase().startsWith(input))
                            .collect(Collectors.toList());
                }
                case "inactivity" -> {
                    String act = args[1].toLowerCase();
                    if (act.equals("exempt") || act.equals("unexempt") || act.equals("info") || act.equals("reset")) {
                        completions = plugin.getClanManager().getAllClans().stream()
                                .map(Clan::getName)
                                .filter(n -> n.toLowerCase().startsWith(input))
                                .collect(Collectors.toList());
                    } else if (act.equals("cleanup")) {
                        completions = Arrays.asList(String.valueOf(plugin.getConfigManager().getClanInactivityCleanupDays()), "confirm").stream()
                                .filter(s -> s.startsWith(input))
                                .collect(Collectors.toList());
                    }
                }
                case "war" -> {
                    Clan baseClan = plugin.getClanManager().getClan(args[1]);
                    if (baseClan != null) {
                        completions = baseClan.getActiveWars().stream()
                                .map(enemyId -> plugin.getClanManager().getClan(enemyId))
                                .filter(java.util.Objects::nonNull)
                                .map(Clan::getName)
                                .filter(n -> n.toLowerCase().startsWith(input))
                                .collect(Collectors.toList());
                    }
                }
                case "setlevel" -> {
                    for (int i = 1; i <= plugin.getLevelManager().getMaxLevel(); i++) {
                        String level = String.valueOf(i);
                        if (level.startsWith(input)) {
                            completions.add(level);
                        }
                    }
                }
                case "setleader" -> {
                    Clan clan = plugin.getClanManager().getClan(args[1]);
                    if (clan != null) {
                        completions = clan.getMembers().values().stream()
                                .map(ClanMember::getName)
                                .filter(n -> n.toLowerCase().startsWith(input))
                                .collect(Collectors.toList());
                    }
                }
                case "forcejoin", "promote", "demote" -> {
                    completions = plugin.getClanManager().getAllClans().stream()
                            .map(Clan::getName)
                            .filter(n -> n.toLowerCase().startsWith(input))
                            .collect(Collectors.toList());
                }
                case "bold" -> {
                    completions = Arrays.asList("true", "false").stream()
                            .filter(s -> s.startsWith(input))
                            .collect(Collectors.toList());
                }
                case "info" -> {
                    String mode = args[1].toLowerCase();
                    if (mode.equals("clan")) {
                        completions = plugin.getClanManager().getAllClans().stream()
                                .map(Clan::getName)
                                .filter(n -> n.toLowerCase().startsWith(input))
                                .collect(Collectors.toList());
                    } else if (mode.equals("player")) {
                        completions = Arrays.stream(Bukkit.getOfflinePlayers())
                                .map(OfflinePlayer::getName)
                                .filter(java.util.Objects::nonNull)
                                .filter(n -> n.toLowerCase().startsWith(input))
                                .collect(Collectors.toList());
                    }
                }
                case "warp" -> {
                    Clan clan = plugin.getClanManager().getClan(args[1]);
                    List<String> options = new ArrayList<>();
                    options.add("list");
                    if (clan != null) {
                        options.addAll(clan.getWarps().keySet());
                    }
                    completions = options.stream()
                            .filter(n -> n.toLowerCase().startsWith(input))
                            .collect(Collectors.toList());
                }
            }

        } else if (args.length == 4 && args[0].equalsIgnoreCase("war")) {
            String input = args[3].toLowerCase();
            if ("delete".startsWith(input)) {
                completions.add("delete");
            }
        } else if (args.length == 4 && args[0].equalsIgnoreCase("inactivity")) {
            String input = args[3].toLowerCase();
            if (args[1].equalsIgnoreCase("exempt")) {
                completions = Arrays.asList("on", "off").stream()
                        .filter(s -> s.startsWith(input))
                        .collect(Collectors.toList());
            } else if (args[1].equalsIgnoreCase("cleanup") && !"confirm".equalsIgnoreCase(args[2])) {
                if ("confirm".startsWith(input)) {
                    completions.add("confirm");
                }
            }
        }

        return completions;
    }

    private UUID resolveNonBlockingUuid(String name, Player onlinePlayer, Clan preferredClan) {
        if (onlinePlayer != null) {
            return onlinePlayer.getUniqueId();
        }
        if (name == null || name.isBlank()) {
            return null;
        }
        if (preferredClan != null) {
            for (ClanMember m : preferredClan.getMembers().values()) {
                if (m.getName() != null && m.getName().equalsIgnoreCase(name)) {
                    return m.getUuid();
                }
            }
        }
        for (Clan c : plugin.getClanManager().getAllClans()) {
            for (ClanMember m : c.getMembers().values()) {
                if (m.getName() != null && m.getName().equalsIgnoreCase(name)) {
                    return m.getUuid();
                }
            }
        }
        org.bukkit.OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached != null ? cached.getUniqueId() : null;
    }
}
