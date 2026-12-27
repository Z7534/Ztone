package de.Z7534.ztone.clansystem.managers;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.Clan;
import de.Z7534.ztone.clansystem.models.ClanMember;
import de.Z7534.ztone.clansystem.models.ClanWar;
import de.Z7534.ztone.clansystem.models.Permission;
import de.Z7534.ztone.clansystem.utils.ColorUtils;
import de.Z7534.ztone.util.SmallCapsUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class WarManager {

    private static final double TOTAL_WIN_MONEY = 100_000.0;
    private static final int TOTAL_WIN_POINTS = 400;
    private static final double LOSE_MONEY_PENALTY = 50_000.0;
    private static final int LOSE_POINTS_PENALTY = 200;
    private static final long ALLY_INVITE_TIMEOUT_MS = 5L * 60L * 1000L;

    public static final class WarAllyInvite {
        public final int warId;
        public final int invitingMainClanId;
        public final int allyClanId;
        public final long createdAt;

        public WarAllyInvite(int warId, int invitingMainClanId, int allyClanId) {
            this.warId = warId;
            this.invitingMainClanId = invitingMainClanId;
            this.allyClanId = allyClanId;
            this.createdAt = System.currentTimeMillis();
        }
    }

    private final Ztone plugin;
    private final Map<Integer, ClanWar> activeWars;
    private final Map<String, ClanWar> warsByClanPair;
    private final Map<Integer, BukkitTask> preparationTasks;
    private final Map<String, WarAllyInvite> pendingAllyInvites;

    public WarManager(Ztone plugin) {
        this.plugin = plugin;
        this.activeWars = new ConcurrentHashMap<>();
        this.warsByClanPair = new ConcurrentHashMap<>();
        this.preparationTasks = new ConcurrentHashMap<>();
        this.pendingAllyInvites = new ConcurrentHashMap<>();
    }

    public void registerWar(ClanWar war) {
        activeWars.put(war.getId(), war);
        warsByClanPair.put(getWarKey(war.getAttackerClanId(), war.getDefenderClanId()), war);

        if (war.isInPreparation()) {
            int prepSeconds = plugin.getConfigManager().getWarPreparationTimeSeconds();
            long finishTime = war.getPvpStartTime() > 0 ? war.getPvpStartTime() : (war.getStartedAt() + (prepSeconds * 1000L));
            long remainingMillis = finishTime - System.currentTimeMillis();
            if (remainingMillis > 0) {
                long ticks = Math.max(1L, remainingMillis / 50L);
                schedulePvpActivation(war.getId(), ticks);
            } else {
                activateWarPvP(war.getId());
            }
        }
    }

    private String getWarKey(int clanIdA, int clanIdB) {
        int first = Math.min(clanIdA, clanIdB);
        int second = Math.max(clanIdA, clanIdB);
        return first + "-" + second;
    }

    private String getAllyInviteKey(int invitingMainClanId, int allyClanId) {
        return invitingMainClanId + "->" + allyClanId;
    }

    public ClanWar declareWar(Clan attacker, Clan defender) {
        if (!attacker.hasAnyMemberWithPermission(Permission.WAR_ALWAYS_PVP) || !defender.hasAnyMemberWithPermission(Permission.WAR_ALWAYS_PVP)) {
            return null;
        }
        if (attacker.isInDebt() || defender.isInDebt()) {
            return null;
        }
        if (getActiveWarForClanOrAlly(attacker.getId()) != null || getActiveWarForClanOrAlly(defender.getId()) != null) {
            return null;
        }
        if (attacker.hasWarCooldown() || defender.hasWarCooldown()) {
            return null;
        }
        if (!attacker.isWarsEnabled() || !defender.isWarsEnabled()) {
            return null;
        }

        // Alle Mitglieder mit WAR_ALWAYS_PVP nehmen teil (kein Limit mehr!)
        List<UUID> attackerEligible = new ArrayList<>();
        for (ClanMember m : attacker.getMembers().values()) {
            if (m.hasPermission(Permission.WAR_ALWAYS_PVP)) {
                attackerEligible.add(m.getUuid());
            }
        }

        List<UUID> defenderEligible = new ArrayList<>();
        for (ClanMember m : defender.getMembers().values()) {
            if (m.hasPermission(Permission.WAR_ALWAYS_PVP)) {
                defenderEligible.add(m.getUuid());
            }
        }

        if (attackerEligible.isEmpty() || defenderEligible.isEmpty()) {
            return null;
        }

        ClanWar war = new ClanWar(attacker.getId(), defender.getId());
        war.setParticipants(attacker.getId(), attackerEligible);
        war.setParticipants(defender.getId(), defenderEligible);

        int prepSeconds = plugin.getConfigManager().getWarPreparationTimeSeconds();
        if (prepSeconds > 0) {
            war.setStatus(ClanWar.WarStatus.PREPARATION);
            war.setPvpActive(false);
            war.setPvpStartTime(System.currentTimeMillis() + (prepSeconds * 1000L));
        } else {
            war.setStatus(ClanWar.WarStatus.ACTIVE);
            war.setPvpActive(true);
            war.setPvpStartTime(System.currentTimeMillis());
        }

        int warId = plugin.getDatabaseManager().createWar(war).join();
        if (warId == -1) {
            return null;
        }

        war.setId(warId);
        registerWar(war);

        plugin.getDatabaseManager().saveWarParticipants(warId, attacker.getId(), attackerEligible);
        plugin.getDatabaseManager().saveWarParticipants(warId, defender.getId(), defenderEligible);

        attacker.addWar(defender.getId());
        defender.addWar(attacker.getId());

        if (plugin.getActivityLogManager() != null) {
            plugin.getActivityLogManager().logDiplomacy(attacker.getId(), null, "System",
                    "WAR_DECLARE", "Clankrieg gegen '" + defender.getName() + "' erklärt");
            plugin.getActivityLogManager().logDiplomacy(defender.getId(), null, "System",
                    "WAR_DECLARE", "Kriegserklärung von '" + attacker.getName() + "' erhalten");
        }

        String declaredMessage = plugin.getMessageManager().get("broadcast.war-declared",
                MessageManager.of("clan", attacker.getColoredName(), "enemy", defender.getColoredName()));
        attacker.broadcastMessage(declaredMessage);
        defender.broadcastMessage(declaredMessage);

        int reqAttacker = war.getRequiredDeathsToLose(attacker.getId());
        int reqDefender = war.getRequiredDeathsToLose(defender.getId());
        String infoMsg = formatWithPrefix("&7Teilnehmer: &e" + attackerEligible.size()
                + " &7vs &e" + defenderEligible.size()
                + " &8| &7Sieg bei &c75% &7Eliminierungen (&e" + reqDefender + "&7/&e" + reqAttacker + " &7Kills, 1 Leben)!");
        attacker.broadcastMessage(infoMsg);
        defender.broadcastMessage(infoMsg);

        notifyClanMembersOfWarStatus(attacker, war);
        notifyClanMembersOfWarStatus(defender, war);

        if (prepSeconds > 0) {
            String prepMessage = plugin.getMessageManager().get("war.preparation-started",
                    MessageManager.of("time", String.valueOf(prepSeconds), "clan", attacker.getColoredName(), "enemy", defender.getColoredName()));
            attacker.broadcastMessage(prepMessage);
            defender.broadcastMessage(prepMessage);

            schedulePvpActivation(warId, prepSeconds * 20L);
        }

        return war;
    }

    /**
     * Nur rein, nicht raus: Bekommt ein Mitglied während eines laufenden Krieges die Permission
     * WAR_ALWAYS_PVP (z. B. Beförderung, Rang-Update, Beitritt), wird es sofort als Teilnehmer
     * hinzugefügt. Ein Verlust der Permission entfernt es NICHT mehr aus dem Krieg.
     */
    public void syncParticipantIfEligible(Clan clan, UUID uuid) {
        if (clan == null || uuid == null) return;
        ClanWar war = getActiveWarForClanOrAlly(clan.getId());
        if (war == null) return;

        ClanMember member = clan.getMember(uuid);
        if (member == null || !member.hasPermission(Permission.WAR_ALWAYS_PVP)) {
            return;
        }
        if (war.isParticipant(uuid)) {
            return;
        }

        if (war.addParticipant(clan.getId(), uuid)) {
            plugin.getDatabaseManager().addWarParticipant(war.getId(), clan.getId(), uuid);
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) {
                sendPrefixed(p, "&c&lDu wurdest dem laufenden Clankrieg als Kämpfer hinzugefügt! &7(1 Leben)");
            }
            if (plugin.getGlowManager() != null) {
                plugin.getGlowManager().refresh(clan);
            }
        }
    }

    public void syncClanParticipants(Clan clan) {
        if (clan == null) return;
        if (getActiveWarForClanOrAlly(clan.getId()) == null) return;
        for (ClanMember member : clan.getMembers().values()) {
            if (member.hasPermission(Permission.WAR_ALWAYS_PVP)) {
                syncParticipantIfEligible(clan, member.getUuid());
            }
        }
    }

    // ==================== WAR-ALLIES ====================

    /**
     * Prüft, ob ein verbündeter Clan in den aktiven Krieg eingeladen werden darf.
     * Gibt null zurück, wenn erlaubt; sonst eine SmallCaps-Fehlermeldung.
     */
    public String validateAllyInvite(Clan mainClan, Clan allyClan) {
        if (mainClan == null || allyClan == null) {
            return SmallCapsUtil.toSmallCaps("§cUngültiger Clan!");
        }
        ClanWar war = getActiveMainWar(mainClan.getId());
        if (war == null) {
            return SmallCapsUtil.toSmallCaps("§cDein Clan befindet sich aktuell in keinem eigenen Clankrieg!");
        }
        if (mainClan.getId() == allyClan.getId()) {
            return SmallCapsUtil.toSmallCaps("§cDu kannst deinen eigenen Clan nicht einladen!");
        }
        if (!mainClan.isAlliedWith(allyClan.getId())) {
            return SmallCapsUtil.toSmallCaps("§cIhr seid nicht mit §e" + allyClan.getName() + " §cverbündet!");
        }
        int enemyMainId = war.getOpponent(mainClan.getId());
        Clan enemyMain = plugin.getClanManager().getClan(enemyMainId);
        if (enemyMain != null && enemyMain.isAlliedWith(allyClan.getId())) {
            return SmallCapsUtil.toSmallCaps("§e" + allyClan.getName() + " §cist mit beiden Kriegsparteien verbündet und kann nicht eingeladen werden!");
        }
        if (war.involvesOrAlly(allyClan.getId())) {
            return SmallCapsUtil.toSmallCaps("§e" + allyClan.getName() + " §cnimmt bereits an diesem Clankrieg teil!");
        }
        if (getActiveWarForClanOrAlly(allyClan.getId()) != null) {
            return SmallCapsUtil.toSmallCaps("§e" + allyClan.getName() + " §cbefindet sich bereits in einem anderen Clankrieg!");
        }
        if (!allyClan.hasAnyMemberWithPermission(Permission.WAR_ALWAYS_PVP)) {
            return SmallCapsUtil.toSmallCaps("§e" + allyClan.getName() + " §chat keine Mitglieder mit Clankrieg-PvP-Rechten!");
        }
        return null;
    }

    public List<Clan> getInvitableAllies(Clan mainClan) {
        List<Clan> result = new ArrayList<>();
        if (mainClan == null || getActiveMainWar(mainClan.getId()) == null) {
            return result;
        }
        for (int allyId : mainClan.getAllies()) {
            Clan ally = plugin.getClanManager().getClan(allyId);
            if (ally != null && validateAllyInvite(mainClan, ally) == null) {
                result.add(ally);
            }
        }
        return result;
    }

    public boolean inviteAllyToWar(Clan mainClan, Clan allyClan, Player inviter) {
        String error = validateAllyInvite(mainClan, allyClan);
        if (error != null) {
            if (inviter != null) {
                sendPrefixed(inviter, error);
            }
            return false;
        }

        ClanWar war = getActiveMainWar(mainClan.getId());
        String key = getAllyInviteKey(mainClan.getId(), allyClan.getId());
        pendingAllyInvites.put(key, new WarAllyInvite(war.getId(), mainClan.getId(), allyClan.getId()));

        int enemyId = war.getOpponent(mainClan.getId());
        Clan enemy = plugin.getClanManager().getClan(enemyId);
        String enemyName = enemy != null ? enemy.getColoredName() : "?";

        if (inviter != null) {
            sendPrefixed(inviter, "&aDu hast die Allianz &e" + allyClan.getColoredName() + " &ain euren Clankrieg eingeladen!");
            if (plugin.getActivityLogManager() != null) {
                plugin.getActivityLogManager().logDiplomacy(mainClan.getId(), inviter.getUniqueId(), inviter.getName(),
                        "WAR_ALLY_INVITE", "Allianz '" + allyClan.getName() + "' in den Krieg eingeladen");
            }
        }

        String inviteBody = "&e" + mainClan.getColoredName() + " &7lädt euch als Kriegs-Allianz gegen &c" + enemyName + " &7ein!";
        String acceptCmd = "/clan war accept " + mainClan.getName();
        String denyCmd = "/clan war deny " + mainClan.getName();

        for (ClanMember m : allyClan.getMembers().values()) {
            Player p = Bukkit.getPlayer(m.getUuid());
            if (p != null && p.isOnline()) {
                sendPrefixed(p, inviteBody);
                if (m.hasPermission(Permission.WAR_MANAGE) || m.hasPermission(Permission.ALLY_MANAGE) || allyClan.isLeader(m.getUuid())) {
                    plugin.getMessageManager().sendClickableDecision(p, acceptCmd, denyCmd);
                }
            }
        }
        return true;
    }

    public WarAllyInvite getPendingAllyInvite(int invitingMainClanId, int allyClanId) {
        String key = getAllyInviteKey(invitingMainClanId, allyClanId);
        WarAllyInvite invite = pendingAllyInvites.get(key);
        if (invite == null) return null;
        if (System.currentTimeMillis() - invite.createdAt > ALLY_INVITE_TIMEOUT_MS) {
            pendingAllyInvites.remove(key);
            return null;
        }
        return invite;
    }

    public boolean acceptWarAllyInvite(Clan allyClan, Clan invitingMainClan, Player acceptor) {
        WarAllyInvite invite = getPendingAllyInvite(invitingMainClan.getId(), allyClan.getId());
        if (invite == null) {
            if (acceptor != null) {
                sendPrefixed(acceptor, "&cEs liegt keine aktive Kriegs-Einladung von &e" + invitingMainClan.getName() + " &cvor!");
            }
            return false;
        }
        pendingAllyInvites.remove(getAllyInviteKey(invitingMainClan.getId(), allyClan.getId()));

        String error = validateAllyInvite(invitingMainClan, allyClan);
        if (error != null) {
            if (acceptor != null) {
                sendPrefixed(acceptor, error);
            }
            return false;
        }

        ClanWar war = activeWars.get(invite.warId);
        if (war == null || !war.isActive()) {
            if (acceptor != null) {
                sendPrefixed(acceptor, "&cDieser Clankrieg ist bereits beendet!");
            }
            return false;
        }

        List<UUID> allyFighters = new ArrayList<>();
        for (ClanMember m : allyClan.getMembers().values()) {
            if (m.hasPermission(Permission.WAR_ALWAYS_PVP)) {
                allyFighters.add(m.getUuid());
            }
        }

        war.addAlly(invitingMainClan.getId(), allyClan.getId());
        war.setParticipants(allyClan.getId(), allyFighters);
        plugin.getDatabaseManager().saveWarAlly(war.getId(), invitingMainClan.getId(), allyClan.getId());
        plugin.getDatabaseManager().saveWarParticipants(war.getId(), allyClan.getId(), allyFighters);

        String joinedMsg = formatWithPrefix("&aDie Allianz &e" + allyClan.getColoredName()
                + " &aist dem Clankrieg auf der Seite von &e" + invitingMainClan.getColoredName()
                + " &abeigetreten! &7(" + allyFighters.size() + " Kämpfer, 1 Leben)");
        broadcastToAllWarClans(war, joinedMsg);
        notifyClanMembersOfWarStatus(allyClan, war);

        if (plugin.getGlowManager() != null) {
            plugin.getGlowManager().refresh(allyClan);
        }
        if (plugin.getActivityLogManager() != null) {
            UUID actorId = acceptor != null ? acceptor.getUniqueId() : null;
            String actorName = acceptor != null ? acceptor.getName() : "System";
            plugin.getActivityLogManager().logDiplomacy(allyClan.getId(), actorId, actorName,
                    "WAR_ALLY_JOIN", "Clankrieg auf Seite von '" + invitingMainClan.getName() + "' beigetreten");
            plugin.getActivityLogManager().logDiplomacy(invitingMainClan.getId(), actorId, actorName,
                    "WAR_ALLY_JOIN", "Allianz '" + allyClan.getName() + "' ist dem Krieg beigetreten");
        }
        return true;
    }

    public boolean denyWarAllyInvite(Clan allyClan, Clan invitingMainClan, Player denier) {
        WarAllyInvite invite = getPendingAllyInvite(invitingMainClan.getId(), allyClan.getId());
        if (invite == null) {
            if (denier != null) {
                sendPrefixed(denier, "&cEs liegt keine aktive Kriegs-Einladung von &e" + invitingMainClan.getName() + " &cvor!");
            }
            return false;
        }
        pendingAllyInvites.remove(getAllyInviteKey(invitingMainClan.getId(), allyClan.getId()));

        if (denier != null) {
            sendPrefixed(denier, "&7Ihr habt die Kriegs-Einladung von &e" + invitingMainClan.getColoredName() + " &7abgelehnt.");
        }
        invitingMainClan.broadcastMessage(formatWithPrefix("&cDie Allianz &e" + allyClan.getColoredName() + " &chat eure Kriegs-Einladung abgelehnt."));
        return true;
    }

    private void broadcastToAllWarClans(ClanWar war, String message) {
        Set<Integer> clanIds = new LinkedHashSet<>();
        clanIds.add(war.getAttackerClanId());
        clanIds.add(war.getDefenderClanId());
        clanIds.addAll(war.getAttackerAllies());
        clanIds.addAll(war.getDefenderAllies());
        for (int id : clanIds) {
            Clan c = plugin.getClanManager().getClan(id);
            if (c != null) {
                c.broadcastMessage(message);
            }
        }
    }

    public void schedulePvpActivation(int warId, long ticks) {
        BukkitTask existing = preparationTasks.remove(warId);
        if (existing != null) {
            existing.cancel();
        }

        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> activateWarPvP(warId), ticks);
        preparationTasks.put(warId, task);
    }

    public void activateWarPvP(int warId) {
        BukkitTask task = preparationTasks.remove(warId);
        if (task != null) {
            task.cancel();
        }

        ClanWar war = activeWars.get(warId);
        if (war == null || war.getStatus() == ClanWar.WarStatus.ENDED) {
            return;
        }

        war.setStatus(ClanWar.WarStatus.ACTIVE);
        war.setPvpActive(true);
        war.setPvpStartTime(System.currentTimeMillis());
        plugin.getDatabaseManager().updateWar(war);

        Clan clanA = plugin.getClanManager().getClan(war.getAttackerClanId());
        Clan clanB = plugin.getClanManager().getClan(war.getDefenderClanId());

        String activatedMsg = plugin.getMessageManager().get("war.pvp-activated",
                MessageManager.of("clan", clanA != null ? clanA.getColoredName() : "?",
                        "enemy", clanB != null ? clanB.getColoredName() : "?"));

        broadcastToAllWarClans(war, activatedMsg);
        if (clanA != null) broadcastWarStartEffects(clanA);
        if (clanB != null) broadcastWarStartEffects(clanB);
        for (int allyId : war.getAttackerAllies()) {
            Clan ally = plugin.getClanManager().getClan(allyId);
            if (ally != null) broadcastWarStartEffects(ally);
        }
        for (int allyId : war.getDefenderAllies()) {
            Clan ally = plugin.getClanManager().getClan(allyId);
            if (ally != null) broadcastWarStartEffects(ally);
        }
    }

    private void broadcastWarStartEffects(Clan clan) {
        for (ClanMember member : clan.getMembers().values()) {
            Player p = Bukkit.getPlayer(member.getUuid());
            if (p != null && p.isOnline()) {
                p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.0f);
                Title title = Title.title(
                        Component.text(SmallCapsUtil.toSmallCaps("§c§lKrieg gestartet!")),
                        Component.text(SmallCapsUtil.toSmallCaps("§ePvP ist ab sofort aktiv!")),
                        Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3000), Duration.ofMillis(1000))
                );
                p.showTitle(title);
            }
        }
    }

    public void endWar(int clanIdA, int clanIdB, Integer winnerId) {
        String key = getWarKey(clanIdA, clanIdB);
        ClanWar war = warsByClanPair.get(key);

        if (war == null || !war.isActive()) {
            return;
        }

        BukkitTask task = preparationTasks.remove(war.getId());
        if (task != null) {
            task.cancel();
        }
        pendingAllyInvites.values().removeIf(inv -> inv.warId == war.getId());

        war.end(winnerId);
        plugin.getDatabaseManager().updateWar(war);

        activeWars.remove(war.getId());
        warsByClanPair.remove(key);

        Clan clanA = plugin.getClanManager().getClan(clanIdA);
        Clan clanB = plugin.getClanManager().getClan(clanIdB);

        long warCooldown = System.currentTimeMillis() + (12L * 60 * 60 * 1000L);
        if (clanA != null) {
            clanA.removeWar(clanIdB);
            clanA.setWarCooldownUntil(warCooldown);
            plugin.getClanManager().updateClanInDatabase(clanA);
        }
        if (clanB != null) {
            clanB.removeWar(clanIdA);
            clanB.setWarCooldownUntil(warCooldown);
            plugin.getClanManager().updateClanInDatabase(clanB);
        }

        String winnerName = "Unentschieden";
        if (winnerId != null) {
            int loserId = (winnerId == clanIdA) ? clanIdB : clanIdA;
            Clan winnerMain = plugin.getClanManager().getClan(winnerId);
            Clan loserMain = plugin.getClanManager().getClan(loserId);

            if (winnerMain != null) {
                winnerName = winnerMain.getColoredName();

                List<Clan> winningClans = new ArrayList<>();
                winningClans.add(winnerMain);
                for (int allyId : war.getAlliesForMainClan(winnerId)) {
                    Clan ally = plugin.getClanManager().getClan(allyId);
                    if (ally != null) {
                        winningClans.add(ally);
                    }
                }

                int splitCount = winningClans.size();
                double moneyShare = Math.round((TOTAL_WIN_MONEY / splitCount) * 100.0) / 100.0;
                int pointsShare = TOTAL_WIN_POINTS / splitCount;
                int warpsShare = (splitCount == 1) ? 3 : 1;
                String warpsText = warpsShare == 1 ? "1 dauerhafter Warp" : (warpsShare + " dauerhafte Warps");
                String formattedMoney = String.format(java.util.Locale.GERMANY, "%,.0f", moneyShare);

                if (winningClans.size() > 1) {
                    List<String> allyNames = new ArrayList<>();
                    for (int i = 1; i < winningClans.size(); i++) {
                        allyNames.add(winningClans.get(i).getColoredName());
                    }
                    winnerName = winnerMain.getColoredName() + " &7(+ " + String.join("&7, ", allyNames) + "&7)";
                }

                for (Clan wc : winningClans) {
                    plugin.getClanManager().addPointsToClan(wc, pointsShare);
                    wc.setBonusWarps(wc.getBonusWarps() + warpsShare);
                    wc.setBalance(wc.getBalance() + moneyShare);
                    plugin.getClanManager().updateClanInDatabase(wc);

                    wc.broadcastMessage(plugin.getMessageManager().get("war.won",
                            MessageManager.of(
                                    "points", String.valueOf(pointsShare),
                                    "warps", warpsText,
                                    "money", formattedMoney)));
                }
            }

            if (loserMain != null) {
                loserMain.setPoints(Math.max(0, loserMain.getPoints() - LOSE_POINTS_PENALTY));
                loserMain.setBalance(loserMain.getBalance() - LOSE_MONEY_PENALTY);
                plugin.getClanManager().updateClanInDatabase(loserMain);

                loserMain.broadcastMessage(plugin.getMessageManager().get("war.lost",
                        MessageManager.of("points", String.valueOf(LOSE_POINTS_PENALTY), "money", "50.000")));
                if (loserMain.isInDebt()) {
                    loserMain.broadcastMessage(plugin.getMessageManager().get("war.debt-warning",
                            MessageManager.of("debt", String.format(java.util.Locale.GERMANY, "%,.2f", loserMain.getDebt()))));
                }
            }
        }

        String endedMessage = plugin.getMessageManager().get("broadcast.war-ended",
                MessageManager.of("clan", clanA != null ? clanA.getColoredName() : "?",
                        "enemy", clanB != null ? clanB.getColoredName() : "?",
                        "winner", winnerName));
        broadcastToAllWarClans(war, endedMessage);

        if (plugin.getActivityLogManager() != null) {
            String plainWinner = ColorUtils.stripColors(winnerName);
            if (clanA != null) {
                plugin.getActivityLogManager().logDiplomacy(clanA.getId(), null, "System",
                        "WAR_END", "Krieg gegen '" + (clanB != null ? clanB.getName() : "?") + "' beendet (Sieger: " + plainWinner + ")");
            }
            if (clanB != null) {
                plugin.getActivityLogManager().logDiplomacy(clanB.getId(), null, "System",
                        "WAR_END", "Krieg gegen '" + (clanA != null ? clanA.getName() : "?") + "' beendet (Sieger: " + plainWinner + ")");
            }
        }
    }

    public boolean deleteWar(int clanIdA, int clanIdB) {
        String key = getWarKey(clanIdA, clanIdB);
        ClanWar war = warsByClanPair.remove(key);
        if (war == null) {
            for (ClanWar w : activeWars.values()) {
                if (w.involves(clanIdA) && w.involves(clanIdB)) {
                    war = w;
                    break;
                }
            }
        }
        if (war == null) {
            return false;
        }

        final int removedWarId = war.getId();
        activeWars.remove(removedWarId);
        warsByClanPair.remove(key);
        pendingAllyInvites.values().removeIf(inv -> inv.warId == removedWarId);

        BukkitTask task = preparationTasks.remove(removedWarId);
        if (task != null) {
            task.cancel();
        }

        plugin.getDatabaseManager().deleteWar(removedWarId);

        Clan clanA = plugin.getClanManager().getClan(clanIdA);
        Clan clanB = plugin.getClanManager().getClan(clanIdB);

        if (clanA != null) {
            clanA.removeWar(clanIdB);
            plugin.getClanManager().updateClanInDatabase(clanA);
            if (plugin.getGlowManager() != null) {
                plugin.getGlowManager().refresh(clanA);
            }
        }
        if (clanB != null) {
            clanB.removeWar(clanIdA);
            plugin.getClanManager().updateClanInDatabase(clanB);
            if (plugin.getGlowManager() != null) {
                plugin.getGlowManager().refresh(clanB);
            }
        }

        String adminDeletedMsg = plugin.getMessageManager().get("war.admin-deleted",
                MessageManager.of("clan", clanA != null ? clanA.getColoredName() : "?",
                        "enemy", clanB != null ? clanB.getColoredName() : "?"));
        broadcastToAllWarClans(war, adminDeletedMsg);

        if (plugin.getActivityLogManager() != null) {
            if (clanA != null) {
                plugin.getActivityLogManager().logDiplomacy(clanA.getId(), null, "Admin",
                        "WAR_DELETE", "Krieg gegen '" + (clanB != null ? clanB.getName() : "?") + "' durch Admin gelöscht");
            }
            if (clanB != null) {
                plugin.getActivityLogManager().logDiplomacy(clanB.getId(), null, "Admin",
                        "WAR_DELETE", "Krieg gegen '" + (clanA != null ? clanA.getName() : "?") + "' durch Admin gelöscht");
            }
        }

        return true;
    }

    public void surrender(Clan surrendering, Clan opponent) {
        ClanWar war = getWarBetween(surrendering.getId(), opponent.getId());
        if (war == null) {
            return;
        }
        endWar(surrendering.getId(), opponent.getId(), opponent.getId());
    }

    public ClanWar getWarBetween(int clanIdA, int clanIdB) {
        return warsByClanPair.get(getWarKey(clanIdA, clanIdB));
    }

    public ClanWar getActiveMainWar(int mainClanId) {
        for (ClanWar war : activeWars.values()) {
            if (war.isActive() && war.involves(mainClanId)) {
                return war;
            }
        }
        return null;
    }

    public ClanWar getActiveWarForClanOrAlly(int clanId) {
        for (ClanWar war : activeWars.values()) {
            if (war.isActive() && war.involvesOrAlly(clanId)) {
                return war;
            }
        }
        return null;
    }

    public ClanWar getActiveWarBetweenSides(int clanIdA, int clanIdB) {
        for (ClanWar war : activeWars.values()) {
            if (war.isActive() && war.areOpposingSides(clanIdA, clanIdB)) {
                return war;
            }
        }
        return null;
    }

    public boolean areAtWar(int clanIdA, int clanIdB) {
        ClanWar war = getWarBetween(clanIdA, clanIdB);
        return war != null && war.isActive();
    }

    public boolean isWarPvpActive(int clanIdA, int clanIdB) {
        ClanWar war = getWarBetween(clanIdA, clanIdB);
        return war != null && war.isPvpActive();
    }

    public void recordKill(UUID killerUuid, UUID victimUuid, int killerClanId, int victimClanId) {
        ClanWar war = getActiveWarBetweenSides(killerClanId, victimClanId);
        if (war == null || !war.isPvpActive()) {
            return;
        }
        if (!war.isActiveParticipant(killerUuid) || !war.isActiveParticipant(victimUuid)) {
            return;
        }

        int points = plugin.getConfigManager().getWarKillPoints();
        war.addKill(killerUuid, killerClanId, points);

        plugin.getDatabaseManager().addWarKill(war.getId(), killerUuid, victimUuid, killerClanId, points);
        plugin.getDatabaseManager().updateWar(war);

        Clan killerClan = plugin.getClanManager().getClan(killerClanId);
        Clan victimClan = plugin.getClanManager().getClan(victimClanId);

        if (killerClan != null) {
            plugin.getClanManager().addPointsToClan(killerClan, points);
        }

        if (victimClan != null) {
            ClanMember victimMember = victimClan.getMember(victimUuid);
            String victimName = victimMember != null ? victimMember.getName() : "Unbekannt";
            war.addParticipantDeath(victimUuid);

            boolean victimIsMainClan = war.involves(victimClanId);
            if (victimIsMainClan) {
                int dead = war.getDeadMainParticipants(victimClanId);
                int required = war.getRequiredDeathsToLose(victimClanId);
                String deathMsg = formatWithPrefix("&e" + victimName
                        + " &7(&e" + victimClan.getColoredName() + "&7) wurde im Clankrieg eliminiert! &4(Ausgeschieden &8| &c" + dead + "/" + required + "&4)");
                broadcastToAllWarClans(war, deathMsg);

                if (war.hasMainClanLost(victimClanId)) {
                    int winnerMainClanId = war.getOpponent(victimClanId);
                    endWar(war.getAttackerClanId(), war.getDefenderClanId(), winnerMainClanId);
                }
            } else {
                // Ally-Spieler ausgeschieden – zählt NICHT zur 75%-Siegquote!
                String deathMsg = formatWithPrefix("&e" + victimName
                        + " &7(Allianz &b" + victimClan.getColoredName() + "&7) wurde im Clankrieg eliminiert und ist ausgeschieden!");
                broadcastToAllWarClans(war, deathMsg);
            }
        }
    }

    public List<ClanWar> getActiveWarsForClan(int clanId) {
        List<ClanWar> wars = new ArrayList<>();
        for (ClanWar war : activeWars.values()) {
            if (war.involvesOrAlly(clanId) && war.isActive()) {
                wars.add(war);
            }
        }
        return wars;
    }

    public List<ClanWar> getWarHistory(int clanId) {
        return plugin.getDatabaseManager().loadWarHistory(clanId);
    }

    public Collection<ClanWar> getAllActiveWars() {
        return Collections.unmodifiableCollection(activeWars.values());
    }

    private String formatWithPrefix(String body) {
        return plugin.getMessageManager().getPrefix() + SmallCapsUtil.toSmallCaps(body);
    }

    private void sendPrefixed(Player player, String body) {
        if (player == null || !player.isOnline()) return;
        player.sendMessage(ColorUtils.colorize(formatWithPrefix(body)));
    }

    private void notifyClanMembersOfWarStatus(Clan clan, ClanWar war) {
        for (ClanMember m : clan.getMembers().values()) {
            Player p = Bukkit.getPlayer(m.getUuid());
            if (p != null && p.isOnline()) {
                if (war.isParticipant(m.getUuid())) {
                    sendPrefixed(p, "&c&lDu nimmst als Kämpfer an diesem Clankrieg teil! &7(1 Leben)");
                } else {
                    sendPrefixed(p, "&7Du nimmst an diesem Clankrieg als Zuschauer teil.");
                }
            }
        }
    }
}
