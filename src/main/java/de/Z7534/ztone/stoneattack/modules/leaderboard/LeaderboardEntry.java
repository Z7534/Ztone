package de.Z7534.ztone.stoneattack.modules.leaderboard;

import java.util.UUID;

public record LeaderboardEntry(UUID uuid, String name, double rawValue, String formattedValue) {
}
