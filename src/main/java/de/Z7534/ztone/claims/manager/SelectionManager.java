package de.Z7534.ztone.claims.manager;

import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.ChunkPos;
import de.Z7534.ztone.claims.model.SelectionSession;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class SelectionManager {

    private static final int MAX_CORNER_AREA_CHUNKS = 2500;

    private final ClaimManager claimManager;
    private final Map<UUID, SelectionSession> sessions = new HashMap<>();
    private Consumer<UUID> onEnd;

    public SelectionManager(ClaimManager claimManager) {
        this.claimManager = claimManager;
    }

    public void setOnEnd(Consumer<UUID> onEnd) {
        this.onEnd = onEnd;
    }

    public boolean isActive(UUID player) {
        return sessions.containsKey(player);
    }

    public SelectionSession start(UUID player) {
        SelectionSession session = new SelectionSession(player);
        sessions.put(player, session);
        return session;
    }

    public SelectionSession get(UUID player) {
        return sessions.get(player);
    }

    public void end(UUID player) {
        SelectionSession removed = sessions.remove(player);
        if (removed != null && onEnd != null) {
            onEnd.accept(player);
        }
    }

    public enum ClickResult {
        MARKED_CLAIM, MARKED_UNCLAIM, UNMARKED, FOREIGN, SPAWN_PROTECTED, END_PROTECTED, DIMENSION_DISABLED, NOT_ENOUGH_SLOTS, WORLDGUARD_PROTECTED
    }

    public enum CornerResultType {
        FIRST_CORNER_SET,
        AREA_PROCESSED,
        AREA_TOO_LARGE,
        DIMENSION_DISABLED
    }

    public record CornerResult(
            CornerResultType type,
            ChunkPos corner,
            boolean cornerAlreadyClaimed,
            int markedCount,
            int alreadySelectedCount,
            int alreadyClaimedCount,
            int protectedCount,
            int noSlotCount,
            int maxAreaChunks
    ) {
        public static CornerResult firstCornerSet(ChunkPos corner, boolean alreadyClaimed) {
            return new CornerResult(CornerResultType.FIRST_CORNER_SET, corner, alreadyClaimed, 0, 0, 0, 0, 0, MAX_CORNER_AREA_CHUNKS);
        }

        public static CornerResult areaProcessed(ChunkPos secondCorner, int markedCount, int alreadySelectedCount,
                                                 int alreadyClaimedCount, int protectedCount, int noSlotCount) {
            return new CornerResult(CornerResultType.AREA_PROCESSED, secondCorner, false,
                    markedCount, alreadySelectedCount, alreadyClaimedCount, protectedCount, noSlotCount, MAX_CORNER_AREA_CHUNKS);
        }

        public static CornerResult areaTooLarge(ChunkPos secondCorner) {
            return new CornerResult(CornerResultType.AREA_TOO_LARGE, secondCorner, false, 0, 0, 0, 0, 0, MAX_CORNER_AREA_CHUNKS);
        }

        public static CornerResult dimensionDisabled(ChunkPos corner) {
            return new CornerResult(CornerResultType.DIMENSION_DISABLED, corner, false, 0, 0, 0, 0, 0, MAX_CORNER_AREA_CHUNKS);
        }
    }

    public ClickResult handleClick(Player player, ChunkPos pos, boolean bypass) {
        UUID playerUuid = player.getUniqueId();
        SelectionSession session = sessions.get(playerUuid);
        if (session == null) return null;

        if (session.toClaim().contains(pos)) {
            session.toClaim().remove(pos);
            return ClickResult.UNMARKED;
        }
        if (session.toUnclaim().contains(pos)) {
            session.toUnclaim().remove(pos);
            return ClickResult.UNMARKED;
        }

        Claim owner = claimManager.getClaimAt(pos);
        if (owner != null && owner.owner().equals(playerUuid)) {
            session.toUnclaim().add(pos);
            return ClickResult.MARKED_UNCLAIM;
        }
        if (owner != null) {
            return ClickResult.FOREIGN;
        }

        if (!bypass) {
            if (!claimManager.isDimensionEnabled(pos.world())) {
                return ClickResult.DIMENSION_DISABLED;
            }
            if (claimManager.isSpawnProtected(pos)) {
                return ClickResult.SPAWN_PROTECTED;
            }
            if (claimManager.isEndProtected(pos)) {
                return ClickResult.END_PROTECTED;
            }
            if (claimManager.isWorldGuardProtected(pos)) {
                return ClickResult.WORLDGUARD_PROTECTED;
            }
        }

        if (!hasFreeSlot(player, session)) {
            return ClickResult.NOT_ENOUGH_SLOTS;
        }
        session.toClaim().add(pos);
        return ClickResult.MARKED_CLAIM;
    }

    public CornerResult handleCornerClick(Player player, ChunkPos pos, boolean bypass) {
        UUID playerUuid = player.getUniqueId();
        SelectionSession session = sessions.get(playerUuid);
        if (session == null) return null;

        if (!bypass && !claimManager.isDimensionEnabled(pos.world())) {
            return CornerResult.dimensionDisabled(pos);
        }

        ChunkPos first = session.firstCorner();
        if (first == null || !first.world().equals(pos.world())) {
            session.setFirstCorner(pos);
            boolean claimed = claimManager.getClaimAt(pos) != null;
            return CornerResult.firstCornerSet(pos, claimed);
        }

        session.setFirstCorner(null);

        int minX = Math.min(first.x(), pos.x());
        int maxX = Math.max(first.x(), pos.x());
        int minZ = Math.min(first.z(), pos.z());
        int maxZ = Math.max(first.z(), pos.z());

        long area = (long) (maxX - minX + 1) * (long) (maxZ - minZ + 1);
        if (area > MAX_CORNER_AREA_CHUNKS) {
            return CornerResult.areaTooLarge(pos);
        }

        int marked = 0;
        int alreadySelected = 0;
        int alreadyClaimed = 0;
        int protectedChunks = 0;
        int noSlot = 0;

        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                ChunkPos current = new ChunkPos(pos.world(), cx, cz);

                if (session.toClaim().contains(current)) {
                    alreadySelected++;
                    continue;
                }

                if (claimManager.getClaimAt(current) != null) {
                    alreadyClaimed++;
                    continue;
                }

                if (!bypass) {
                    if (!claimManager.isDimensionEnabled(current.world())
                            || claimManager.isSpawnProtected(current)
                            || claimManager.isEndProtected(current)
                            || claimManager.isWorldGuardProtected(current)) {
                        protectedChunks++;
                        continue;
                    }
                }

                if (!hasFreeSlot(player, session)) {
                    noSlot++;
                    continue;
                }

                session.toClaim().add(current);
                marked++;
            }
        }

        return CornerResult.areaProcessed(pos, marked, alreadySelected, alreadyClaimed, protectedChunks, noSlot);
    }

    public int getPendingUsedSlots(Player player, SelectionSession session) {
        int used = claimManager.getUsedClaimSlots(player.getUniqueId());
        if (session == null) return used;
        return Math.max(0, used - session.toUnclaim().size() + session.toClaim().size());
    }

    private boolean hasFreeSlot(Player player, SelectionSession session) {
        int max = claimManager.getMaxClaimSlots(player);
        return getPendingUsedSlots(player, session) < max;
    }
}
