package de.Z7534.ztone.clansystem.models;

import java.util.HashMap;
import java.util.Map;
import java.util.*;

public class ClanWar {

    public enum WarStatus {
        PREPARATION,
        ACTIVE,
        ENDED
    }

    private int id;
    private int attackerClanId;
    private int defenderClanId;
    private WarStatus status;
    private long startedAt;
    private long endedAt;
    private Integer winnerClanId;

    private long pvpStartTime;
    private boolean pvpActive;

    private Map<UUID, Integer> attackerKills;
    private Map<UUID, Integer> defenderKills;
    private Map<UUID, Integer> participantDeaths;

    private final Set<UUID> attackerParticipants;
    private final Set<UUID> defenderParticipants;
    private final Set<Integer> attackerAllies;
    private final Set<Integer> defenderAllies;
    private final Map<Integer, Set<UUID>> allyParticipants;

    private int attackerPoints;
    private int defenderPoints;

    public ClanWar(int id, int attackerClanId, int defenderClanId,
                   WarStatus status, long startedAt, long endedAt, Integer winnerClanId) {
        this.id = id;
        this.attackerClanId = attackerClanId;
        this.defenderClanId = defenderClanId;
        this.status = status;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.winnerClanId = winnerClanId;
        this.pvpActive = (status == WarStatus.ACTIVE);
        this.pvpStartTime = 0;
        this.attackerKills = new HashMap<>();
        this.defenderKills = new HashMap<>();
        this.participantDeaths = new HashMap<>();
        this.attackerParticipants = new HashSet<>();
        this.defenderParticipants = new HashSet<>();
        this.attackerAllies = new HashSet<>();
        this.defenderAllies = new HashSet<>();
        this.allyParticipants = new HashMap<>();
        this.attackerPoints = 0;
        this.defenderPoints = 0;
    }

    public ClanWar(int attackerClanId, int defenderClanId) {
        this(-1, attackerClanId, defenderClanId, WarStatus.ACTIVE,
                System.currentTimeMillis(), 0, null);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getAttackerClanId() {
        return attackerClanId;
    }

    public int getDefenderClanId() {
        return defenderClanId;
    }

    public WarStatus getStatus() {
        return status;
    }

    public void setStatus(WarStatus status) {
        this.status = status;
        if (status == WarStatus.ACTIVE) {
            this.pvpActive = true;
        } else if (status == WarStatus.PREPARATION) {
            this.pvpActive = false;
        }
    }

    public long getStartedAt() {
        return startedAt;
    }

    public long getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(long endedAt) {
        this.endedAt = endedAt;
    }

    public Integer getWinnerClanId() {
        return winnerClanId;
    }

    public void setWinnerClanId(Integer winnerClanId) {
        this.winnerClanId = winnerClanId;
    }

    public long getPvpStartTime() {
        return pvpStartTime;
    }

    public void setPvpStartTime(long pvpStartTime) {
        this.pvpStartTime = pvpStartTime;
    }

    public boolean isPvpActive() {
        return pvpActive && status == WarStatus.ACTIVE;
    }

    public void setPvpActive(boolean pvpActive) {
        this.pvpActive = pvpActive;
    }

    public boolean isInPreparation() {
        return status == WarStatus.PREPARATION;
    }

    public boolean isActive() {
        return status == WarStatus.ACTIVE || status == WarStatus.PREPARATION;
    }

    public boolean involves(int clanId) {
        return attackerClanId == clanId || defenderClanId == clanId;
    }

    public int getOpponent(int clanId) {
        if (attackerClanId == clanId) {
            return defenderClanId;
        } else if (defenderClanId == clanId) {
            return attackerClanId;
        }
        return -1;
    }

    public boolean isAttacker(int clanId) {
        return attackerClanId == clanId;
    }

    public boolean isDefender(int clanId) {
        return defenderClanId == clanId;
    }

    public int getAttackerPoints() {
        return attackerPoints;
    }

    public int getDefenderPoints() {
        return defenderPoints;
    }

    public void addKill(UUID killer, int killerClanId, int points) {
        int side = getSideForClan(killerClanId);
        if (side == 1) {
            attackerKills.merge(killer, 1, Integer::sum);
            attackerPoints += points;
        } else if (side == 2) {
            defenderKills.merge(killer, 1, Integer::sum);
            defenderPoints += points;
        }
    }

    public int getTotalAttackerKills() {
        return attackerKills.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int getTotalDefenderKills() {
        return defenderKills.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int getParticipantDeaths(UUID uuid) {
        return participantDeaths.getOrDefault(uuid, 0);
    }

    public int addParticipantDeath(UUID uuid) {
        int d = getParticipantDeaths(uuid) + 1;
        participantDeaths.put(uuid, d);
        return d;
    }

    public void setParticipantDeaths(UUID uuid, int count) {
        participantDeaths.put(uuid, count);
    }

    public Map<UUID, Integer> getParticipantDeaths() {
        return participantDeaths;
    }

    public int getKillsForPlayer(UUID uuid) {
        int kills = 0;
        if (attackerKills.containsKey(uuid)) {
            kills += attackerKills.get(uuid);
        }
        if (defenderKills.containsKey(uuid)) {
            kills += defenderKills.get(uuid);
        }
        return kills;
    }

    public void end(Integer winnerId) {
        this.status = WarStatus.ENDED;
        this.pvpActive = false;
        this.endedAt = System.currentTimeMillis();
        this.winnerClanId = winnerId;
    }

    public Integer determineWinner() {
        if (attackerPoints > defenderPoints) {
            return attackerClanId;
        } else if (defenderPoints > attackerPoints) {
            return defenderClanId;
        }
        return null;
    }

    public void addAlly(int sideMainClanId, int allyClanId) {
        if (sideMainClanId == attackerClanId) {
            attackerAllies.add(allyClanId);
        } else if (sideMainClanId == defenderClanId) {
            defenderAllies.add(allyClanId);
        }
    }

    public Set<Integer> getAttackerAllies() {
        return Collections.unmodifiableSet(attackerAllies);
    }

    public Set<Integer> getDefenderAllies() {
        return Collections.unmodifiableSet(defenderAllies);
    }

    public Set<Integer> getAlliesForMainClan(int mainClanId) {
        if (mainClanId == attackerClanId) return Collections.unmodifiableSet(attackerAllies);
        if (mainClanId == defenderClanId) return Collections.unmodifiableSet(defenderAllies);
        return Collections.emptySet();
    }

    public int getSideForClan(int clanId) {
        if (clanId == attackerClanId || attackerAllies.contains(clanId)) return 1;
        if (clanId == defenderClanId || defenderAllies.contains(clanId)) return 2;
        return 0;
    }

    public int getMainClanIdForSide(int clanId) {
        int side = getSideForClan(clanId);
        if (side == 1) return attackerClanId;
        if (side == 2) return defenderClanId;
        return -1;
    }

    public boolean involvesOrAlly(int clanId) {
        return getSideForClan(clanId) != 0;
    }

    public boolean isAllyInWar(int clanId) {
        return attackerAllies.contains(clanId) || defenderAllies.contains(clanId);
    }

    public boolean areOpposingSides(int clanIdA, int clanIdB) {
        int sideA = getSideForClan(clanIdA);
        int sideB = getSideForClan(clanIdB);
        return sideA != 0 && sideB != 0 && sideA != sideB;
    }

    public boolean addParticipant(int clanId, UUID uuid) {
        if (clanId == attackerClanId) {
            return attackerParticipants.add(uuid);
        } else if (clanId == defenderClanId) {
            return defenderParticipants.add(uuid);
        } else {
            return allyParticipants.computeIfAbsent(clanId, k -> new HashSet<>()).add(uuid);
        }
    }

    public void setParticipants(int clanId, Collection<UUID> uuids) {
        if (clanId == attackerClanId) {
            attackerParticipants.clear();
            if (uuids != null) attackerParticipants.addAll(uuids);
        } else if (clanId == defenderClanId) {
            defenderParticipants.clear();
            if (uuids != null) defenderParticipants.addAll(uuids);
        } else {
            Set<UUID> set = allyParticipants.computeIfAbsent(clanId, k -> new HashSet<>());
            set.clear();
            if (uuids != null) set.addAll(uuids);
        }
    }

    public Set<UUID> getAttackerParticipants() {
        return Collections.unmodifiableSet(attackerParticipants);
    }

    public Set<UUID> getDefenderParticipants() {
        return Collections.unmodifiableSet(defenderParticipants);
    }

    public Set<UUID> getParticipantsFor(int clanId) {
        if (clanId == attackerClanId) {
            return Collections.unmodifiableSet(attackerParticipants);
        } else if (clanId == defenderClanId) {
            return Collections.unmodifiableSet(defenderParticipants);
        }
        return Collections.unmodifiableSet(allyParticipants.getOrDefault(clanId, Collections.emptySet()));
    }

    public Set<UUID> getAllParticipants() {
        Set<UUID> all = new HashSet<>(attackerParticipants);
        all.addAll(defenderParticipants);
        for (Set<UUID> set : allyParticipants.values()) {
            all.addAll(set);
        }
        return all;
    }

    public boolean isParticipant(UUID uuid) {
        if (attackerParticipants.contains(uuid) || defenderParticipants.contains(uuid)) {
            return true;
        }
        for (Set<UUID> set : allyParticipants.values()) {
            if (set.contains(uuid)) {
                return true;
            }
        }
        return false;
    }

    public boolean isParticipant(int clanId, UUID uuid) {
        return getParticipantsFor(clanId).contains(uuid);
    }

    public boolean isEliminated(UUID uuid) {
        return getParticipantDeaths(uuid) >= 1;
    }

    public boolean isActiveParticipant(UUID uuid) {
        return isParticipant(uuid) && !isEliminated(uuid);
    }

    public int getRequiredDeathsToLose(int mainClanId) {
        int total = getParticipantsFor(mainClanId).size();
        if (total <= 0) return 1;
        return Math.max(1, (int) Math.round(total * 0.75));
    }

    public int getDeadMainParticipants(int mainClanId) {
        int dead = 0;
        for (UUID u : getParticipantsFor(mainClanId)) {
            if (isEliminated(u)) {
                dead++;
            }
        }
        return dead;
    }

    public boolean hasMainClanLost(int mainClanId) {
        return getDeadMainParticipants(mainClanId) >= getRequiredDeathsToLose(mainClanId);
    }
}
