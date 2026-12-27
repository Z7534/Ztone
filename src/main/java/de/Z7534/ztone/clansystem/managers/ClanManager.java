package de.Z7534.ztone.clansystem.managers;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.*;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ClanManager {

    public static final String COOLDOWN_LEAVE = "LEAVE";
    public static final String COOLDOWN_CREATE_LEGACY = "CREATE";

    private final Ztone plugin;
    private final Map<Integer, Clan> clansById;
    private final Map<String, Clan> clansByName;
    private final Map<UUID, Clan> playerClans;
    private final Map<UUID, Long> leaveCooldownCache = new ConcurrentHashMap<>();

    public ClanManager(Ztone plugin) {
        this.plugin = plugin;
        this.clansById = new ConcurrentHashMap<>();
        this.clansByName = new ConcurrentHashMap<>();
        this.playerClans = new ConcurrentHashMap<>();
    }

    public void loadAllClans() {
        clansById.clear();
        clansByName.clear();
        playerClans.clear();

        List<Clan> clans = plugin.getDatabaseManager().loadAllClans();
        for (Clan clan : clans) {
            registerClan(clan);
        }

        List<ClanWar> activeWars = plugin.getDatabaseManager().loadActiveWars();
        for (ClanWar war : activeWars) {
            Clan attacker = getClan(war.getAttackerClanId());
            Clan defender = getClan(war.getDefenderClanId());
            if (attacker != null && defender != null) {
                attacker.addWar(defender.getId());
                defender.addWar(attacker.getId());
                plugin.getWarManager().registerWar(war);
            }
        }

        plugin.getLogger().info("Loaded " + clans.size() + " clans from database.");
    }

    public void saveAllClans() {
        de.Z7534.ztone.clansystem.gui.ClanChestGUI.closeAllOpenChests(plugin);
        for (Clan clan : clansById.values()) {
            plugin.getDatabaseManager().updateClan(clan);
            plugin.getDatabaseManager().saveChestSync(clan.getId(), clan.getChestContents());
        }
        plugin.getLogger().info("Saved " + clansById.size() + " clans to database.");
    }

    private void registerClan(Clan clan) {
        clansById.put(clan.getId(), clan);
        clansByName.put(clan.getName().toLowerCase(), clan);
        for (ClanMember member : clan.getMembers().values()) {
            playerClans.put(member.getUuid(), clan);
        }
    }

    public Clan createClan(String name, Player leader) {
        Clan clan = new Clan(name, leader.getUniqueId());

        clan.setIcon(plugin.getLevelManager().getBaseIcon());

        clan.resizeChest(plugin.getLevelManager().getChestSize(clan.getLevel()));

        List<ClanRank> defaultRanks = plugin.getConfigManager().getDefaultRanks();

        return plugin.getDatabaseManager().createClan(clan).thenApply(clanId -> {
            if (clanId == -1) {
                return null;
            }
            clan.setId(clanId);

            for (ClanRank rankTemplate : defaultRanks) {
                ClanRank rank = new ClanRank(rankTemplate.getName(), rankTemplate.getPriority());
                rank.setClanId(clanId);
                rank.setPermissions(new HashSet<>(rankTemplate.getPermissions()));

                int rankId = plugin.getDatabaseManager().createRank(rank).join();
                rank.setId(rankId);
                clan.addRank(rank);
            }

            ClanRank leaderRank = clan.getHighestRank();
            ClanMember leaderMember = new ClanMember(leader.getUniqueId(), clanId, leaderRank.getId());
            leaderMember.setRank(leaderRank);
            leaderMember.setLeader(true);
            clan.addMember(leaderMember);
            plugin.getDatabaseManager().addMember(leaderMember);

            registerClan(clan);

            if (plugin.getActivityLogManager() != null) {
                plugin.getActivityLogManager().logMember(clan.getId(), leader.getUniqueId(), leader.getName(),
                        "CLAN_CREATE", leader.getName() + " hat den Clan '" + clan.getName() + "' gegründet");
            }

            return clan;
        }).join();
    }

    public void disbandClan(Clan clan) {
        de.Z7534.ztone.clansystem.gui.ClanChestGUI.closeForClan(clan.getId());

        for (int warClanId : new HashSet<>(clan.getActiveWars())) {
            plugin.getWarManager().endWar(clan.getId(), warClanId, null);
        }

        for (int allyId : new HashSet<>(clan.getAllies())) {
            plugin.getAllianceManager().breakAlliance(clan.getId(), allyId);
        }

        plugin.getGlowManager().disband(clan);
        if (plugin.getActivityLogManager() != null) {
            plugin.getActivityLogManager().evictClan(clan.getId());
        }
        if (plugin.getClanQuestManager() != null) {
            plugin.getClanQuestManager().evictClan(clan.getId());
        }
        if (plugin.getClanPingManager() != null) {
            plugin.getClanPingManager().clearPing(clan.getId());
        }

        clansById.remove(clan.getId());
        clansByName.remove(clan.getName().toLowerCase());
        for (ClanMember member : clan.getMembers().values()) {
            playerClans.remove(member.getUuid());
        }

        plugin.getDatabaseManager().deleteClan(clan.getId());
    }

    public void addMember(Clan clan, Player player, ClanRank rank) {
        ClanMember member = new ClanMember(player.getUniqueId(), clan.getId(), rank.getId());
        member.setRank(rank);
        clan.addMember(member);
        playerClans.put(player.getUniqueId(), clan);
        plugin.getDatabaseManager().addMember(member);

        plugin.getGlowManager().applyToPlayer(player);
        plugin.getGlowManager().refreshVisibilityForNewMember(clan, player);
        if (plugin.getWarManager() != null) {
            plugin.getWarManager().syncParticipantIfEligible(clan, player.getUniqueId());
        }
        if (plugin.getActivityLogManager() != null) {
            plugin.getActivityLogManager().logMember(clan.getId(), player.getUniqueId(), player.getName(),
                    "MEMBER_JOIN", player.getName() + " ist dem Clan beigetreten");
        }
    }

    public boolean transferLeadership(Clan clan, UUID newLeaderUuid) {
        ClanMember currentLeader = clan.getMember(clan.getLeaderUuid());
        String actorName = currentLeader != null ? currentLeader.getName() : "System";
        return transferLeadership(clan, newLeaderUuid, clan.getLeaderUuid(), actorName);
    }

    public boolean transferLeadership(Clan clan, UUID newLeaderUuid, UUID actorUuid, String actorName) {
        ClanMember newLeader = clan.getMember(newLeaderUuid);
        if (newLeader == null) {
            return false;
        }

        ClanMember oldLeader = clan.getMember(clan.getLeaderUuid());
        if (oldLeader != null) {
            oldLeader.setLeader(false);
        }

        newLeader.setLeader(true);
        clan.setLeaderUuid(newLeaderUuid);

        ClanRank highestRank = clan.getHighestRank();
        if (highestRank != null) {
            newLeader.setRank(highestRank);
            plugin.getDatabaseManager().updateMember(newLeader);
        }

        updateClanInDatabase(clan);
        plugin.getGlowManager().refresh(clan);
        if (plugin.getActivityLogManager() != null) {
            String safeActor = actorName != null && !actorName.isBlank() ? actorName : "System";
            plugin.getActivityLogManager().logMember(clan.getId(), actorUuid, safeActor,
                    "LEADER_TRANSFER", safeActor + " hat die Clan-Leitung an " + newLeader.getName() + " übertragen");
        }
        return true;
    }

    public void removeMember(Clan clan, UUID uuid) {
        removeMember(clan, uuid, true);
    }

    public void removeMember(Clan clan, UUID uuid, boolean logDefaultLeave) {
        de.Z7534.ztone.clansystem.gui.ClanChestGUI.closeForPlayer(uuid);
        Player player = plugin.getServer().getPlayer(uuid);
        ClanMember existing = clan.getMember(uuid);
        String removedName = player != null ? player.getName()
                : (existing != null && existing.getName() != null ? existing.getName() : uuid.toString());

        clan.removeMember(uuid);
        playerClans.remove(uuid);
        plugin.getDatabaseManager().removeMember(uuid);

        if (logDefaultLeave && plugin.getActivityLogManager() != null) {
            plugin.getActivityLogManager().logMember(clan.getId(), uuid, removedName,
                    "MEMBER_LEAVE", removedName + " hat den Clan verlassen");
        }

        if (player != null) {

            plugin.getGlowManager().removeFromPlayer(player);
            plugin.getGlowManager().refreshVisibilityForLeavingMember(clan, player);
        }
    }

    public long applyLeaveCooldown(UUID playerUuid) {
        if (playerUuid == null) {
            return 0L;
        }
        long durationSeconds = plugin.getConfigManager().getLeaveCooldownSeconds();
        if (durationSeconds <= 0L) {
            return 0L;
        }
        long expiresAt = System.currentTimeMillis() + (durationSeconds * 1000L);
        leaveCooldownCache.put(playerUuid, expiresAt);
        plugin.getDatabaseManager().setCooldown(playerUuid, COOLDOWN_LEAVE, expiresAt);
        return durationSeconds;
    }

    public long getLeaveCooldownRemainingSeconds(UUID playerUuid) {
        if (playerUuid == null) {
            return 0L;
        }
        long now = System.currentTimeMillis();
        Long cached = leaveCooldownCache.get(playerUuid);
        if (cached != null) {
            if (cached > now) {
                return (cached - now + 999L) / 1000L;
            }
            leaveCooldownCache.remove(playerUuid, cached);
            return 0L;
        }
        long leaveExpires = plugin.getDatabaseManager().getCooldown(playerUuid, COOLDOWN_LEAVE);
        long legacyExpires = plugin.getDatabaseManager().getCooldown(playerUuid, COOLDOWN_CREATE_LEGACY);
        long effective = Math.max(leaveExpires, legacyExpires);
        if (effective > now) {
            leaveCooldownCache.put(playerUuid, effective);
            return (effective - now + 999L) / 1000L;
        }
        return 0L;
    }

    public boolean clearLeaveCooldown(UUID playerUuid) {
        if (playerUuid == null) {
            return false;
        }
        boolean hadActive = getLeaveCooldownRemainingSeconds(playerUuid) > 0L;
        leaveCooldownCache.remove(playerUuid);
        plugin.getDatabaseManager().clearCooldown(playerUuid, COOLDOWN_LEAVE);
        plugin.getDatabaseManager().clearCooldown(playerUuid, COOLDOWN_CREATE_LEGACY);
        return hadActive;
    }

    public Clan getClan(int id) {
        return clansById.get(id);
    }

    public Clan getClan(String name) {
        return clansByName.get(name.toLowerCase());
    }

    public Clan getClanByPlayer(UUID uuid) {
        return playerClans.get(uuid);
    }

    public Clan getClanByPlayer(Player player) {
        return getClanByPlayer(player.getUniqueId());
    }

    public boolean isInClan(UUID uuid) {
        return playerClans.containsKey(uuid);
    }

    public boolean isInClan(Player player) {
        return isInClan(player.getUniqueId());
    }

    public boolean clanExists(String name) {
        return clansByName.containsKey(name.toLowerCase());
    }

    public Collection<Clan> getAllClans() {
        return Collections.unmodifiableCollection(clansById.values());
    }

    public List<Clan> getClansSortedByLevel() {
        List<Clan> sorted = new ArrayList<>(clansById.values());
        sorted.sort((a, b) -> {
            int levelCompare = Integer.compare(b.getLevel(), a.getLevel());
            if (levelCompare != 0) return levelCompare;
            return Integer.compare(b.getPoints(), a.getPoints());
        });
        return sorted;
    }

    public List<Clan> getClansSortedByPoints() {
        List<Clan> sorted = new ArrayList<>(clansById.values());
        sorted.sort((a, b) -> Integer.compare(b.getPoints(), a.getPoints()));
        return sorted;
    }

    public List<Clan> getClansSortedByMembers() {
        List<Clan> sorted = new ArrayList<>(clansById.values());
        sorted.sort((a, b) -> Integer.compare(b.getMemberCount(), a.getMemberCount()));
        return sorted;
    }

    public boolean renameClan(Clan clan, String newName) {
        if (clanExists(newName)) {
            return false;
        }
        String oldName = clan.getName();
        clansByName.remove(oldName.toLowerCase());
        clan.setName(newName);
        clansByName.put(newName.toLowerCase(), clan);
        updateClanInDatabase(clan);
        return true;
    }

    public boolean isValidClanName(String name) {
        ConfigManager config = plugin.getConfigManager();

        if (name.length() < config.getClanNameMinLength()) {
            return false;
        }
        if (name.length() > config.getClanNameMaxLength()) {
            return false;
        }
        if (config.getClanNamePattern() != null && !config.getClanNamePattern().matcher(name).matches()) {
            return false;
        }
        return true;
    }

    public void updateClanInDatabase(Clan clan) {
        plugin.getDatabaseManager().updateClan(clan);
    }

    public void saveClanChest(Clan clan) {
        plugin.getDatabaseManager().saveChest(clan.getId(), clan.getChestContents());
    }

    public void checkAndApplyLevelUp(Clan clan) {
        LevelManager levelManager = plugin.getLevelManager();
        boolean leveledUp = levelManager.checkLevelUp(clan);

        if (leveledUp) {
            updateClanInDatabase(clan);

            if (plugin.getActivityLogManager() != null) {
                plugin.getActivityLogManager().logOther(clan.getId(), null, "System",
                        "CLAN_LEVEL_UP", "Clan hat Level " + clan.getLevel() + " erreicht!");
            }

            String rewards = levelManager.getRewardsDescription(clan.getLevel());
            for (ClanMember member : clan.getOnlineMembers()) {
                Player player = member.getPlayer();
                if (player != null) {
                    plugin.getMessageManager().send(player, "level.up",
                            MessageManager.of("level", String.valueOf(clan.getLevel())));
                    if (!rewards.isEmpty()) {
                        plugin.getMessageManager().send(player, "level.rewards",
                                MessageManager.of("rewards", rewards));
                    }
                }
            }
        }
    }

    public void addPointsToClan(Clan clan, int points) {
        clan.addPoints(points);
        updateClanInDatabase(clan);
        checkAndApplyLevelUp(clan);
    }

    public enum RankDeleteResult {
        SUCCESS,
        NOT_FOUND,
        HAS_MEMBERS,
        LAST_RANK
    }

    public RankDeleteResult deleteRank(Clan clan, ClanRank rank) {
        if (rank == null || clan.getRank(rank.getId()) == null) {
            return RankDeleteResult.NOT_FOUND;
        }

        long membersWithRank = clan.getMembers().values().stream()
                .filter(m -> m.getRankId() == rank.getId())
                .count();

        if (membersWithRank > 0) {
            return RankDeleteResult.HAS_MEMBERS;
        }

        if (clan.getSortedRanks().size() <= 1) {
            return RankDeleteResult.LAST_RANK;
        }

        clan.removeRank(rank.getId());
        plugin.getDatabaseManager().deleteRank(rank.getId());
        return RankDeleteResult.SUCCESS;
    }

    public enum RankCreateResult {
        SUCCESS,
        ALREADY_EXISTS
    }

    public RankCreateResult createRank(Clan clan, String name) {
        if (clan.getRankByName(name) != null) {
            return RankCreateResult.ALREADY_EXISTS;
        }

        ClanRank newRank = new ClanRank(name, 1);
        newRank.setClanId(clan.getId());
        clan.addRank(newRank);

        plugin.getDatabaseManager().createRank(newRank).thenAccept(rankId -> {
            clan.removeRank(newRank.getId());
            newRank.setId(rankId);
            clan.addRank(newRank);
        });

        return RankCreateResult.SUCCESS;
    }

    public enum RankRenameResult {
        SUCCESS,
        NAME_TAKEN
    }

    public RankRenameResult renameRank(Clan clan, ClanRank rank, String newName) {
        ClanRank existing = clan.getRankByName(newName);
        if (existing != null && existing.getId() != rank.getId()) {
            return RankRenameResult.NAME_TAKEN;
        }

        rank.setName(newName);
        plugin.getDatabaseManager().updateRank(rank);
        return RankRenameResult.SUCCESS;
    }

    public List<Clan> getClansSortedByBalance() {
        List<Clan> sorted = new ArrayList<>(clansById.values());
        sorted.sort((a, b) -> Double.compare(b.getBalance(), a.getBalance()));
        return sorted;
    }

    public List<Clan> getTopClansByBalance(int limit) {
        return getClansSortedByBalance().stream().limit(limit).collect(java.util.stream.Collectors.toList());
    }
}
