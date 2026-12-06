package de.Z7534.ztone.stoneattack.modules.leaderboard;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerSessionManager {

    private final Map<UUID, Map<LeaderboardType, PlayerSessionState>> sessions = new ConcurrentHashMap<>();

    public PlayerSessionState getState(UUID player, LeaderboardType type) {
        return sessions
                .computeIfAbsent(player, p -> new ConcurrentHashMap<>())
                .computeIfAbsent(type, t -> new PlayerSessionState());
    }

    public void resetPlayer(UUID player) {
        Map<LeaderboardType, PlayerSessionState> map = sessions.get(player);
        if (map != null) {
            map.values().forEach(PlayerSessionState::reset);
        }
    }

    public void forget(UUID player) {
        sessions.remove(player);
    }
}
