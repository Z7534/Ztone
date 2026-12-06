package de.Z7534.ztone.stoneattack.modules.leaderboard;

import de.Z7534.ztone.stoneattack.data.dao.ExclusionDao;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ExclusionService {

    private final ExclusionDao dao;
    private final Map<LeaderboardType, Set<UUID>> cache = new ConcurrentHashMap<>();

    public ExclusionService(ExclusionDao dao) {
        this.dao = dao;
    }

    public void loadAll() {
        for (LeaderboardType type : LeaderboardType.values()) {
            Set<UUID> set = ConcurrentHashMap.newKeySet();
            set.addAll(dao.loadExcluded(type.key()));
            cache.put(type, set);
        }
    }

    public boolean isExcluded(LeaderboardType type, UUID uuid) {
        Set<UUID> set = cache.get(type);
        return set != null && set.contains(uuid);
    }

    public void exclude(UUID uuid, LeaderboardType type) {
        if (type == null) {
            excludeFromAll(uuid);
            return;
        }
        dao.exclude(uuid, type.key());
        cache.computeIfAbsent(type, t -> ConcurrentHashMap.newKeySet()).add(uuid);
    }

    public void include(UUID uuid, LeaderboardType type) {
        if (type == null) {
            includeInAll(uuid);
            return;
        }
        dao.include(uuid, type.key());
        Set<UUID> set = cache.get(type);
        if (set != null) {
            set.remove(uuid);
        }
    }

    public void excludeFromAll(UUID uuid) {
        for (LeaderboardType type : LeaderboardType.values()) {
            exclude(uuid, type);
        }
    }

    public void includeInAll(UUID uuid) {
        for (LeaderboardType type : LeaderboardType.values()) {
            include(uuid, type);
        }
    }

    public Set<UUID> getExcluded(LeaderboardType type) {
        return Set.copyOf(cache.getOrDefault(type, Set.of()));
    }
}
