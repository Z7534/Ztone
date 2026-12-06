package de.Z7534.ztone.claims.hook;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import de.Z7534.ztone.claims.model.ChunkPos;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.Map;

public class WorldGuardHook {

    public static Object CLAIM_FLAG;

    private boolean available;

    public WorldGuardHook() {
        try {
            Class.forName("com.sk89q.worldguard.WorldGuard");
            this.available = true;
        } catch (ClassNotFoundException e) {
            this.available = false;
        }
    }

    public static void registerClaimFlag() {
        try {
            Class.forName("com.sk89q.worldguard.WorldGuard");
            Bridge.registerClaimFlag();
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable t) {
            if (CLAIM_FLAG == null) {
                Bukkit.getLogger().warning("[Ztone] Fehler beim Registrieren des WorldGuard-Flags 'claim': " + t.getMessage());
            }
        }
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isChunkInRegion(ChunkPos pos) {
        if (!available || pos == null) {
            return false;
        }
        try {
            return Bridge.isChunkInRegion(pos);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final class Bridge {

        private static StateFlag claimFlag;

        private static void registerClaimFlag() {
            FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
            Flag<?> existing = registry.get("claim");
            if (existing instanceof StateFlag sf) {
                claimFlag = sf;
                CLAIM_FLAG = sf;
                return;
            }

            try {
                StateFlag flag = new StateFlag("claim", true);
                registry.register(flag);
                claimFlag = flag;
                CLAIM_FLAG = flag;
                Bukkit.getLogger().info("[Ztone] WorldGuard Custom-Flag 'claim' erfolgreich registriert (Default: ALLOW)!");
            } catch (Throwable t) {
                Flag<?> fallback = registry.get("claim");
                if (fallback instanceof StateFlag sf) {
                    claimFlag = sf;
                    CLAIM_FLAG = sf;
                } else {
                    throw t;
                }
            }
        }

        private static StateFlag resolveFlag() {
            if (claimFlag != null) {
                return claimFlag;
            }
            if (CLAIM_FLAG instanceof StateFlag sf) {
                claimFlag = sf;
                return sf;
            }
            Flag<?> existing = WorldGuard.getInstance().getFlagRegistry().get("claim");
            if (existing instanceof StateFlag sf) {
                claimFlag = sf;
                CLAIM_FLAG = sf;
                return sf;
            }
            return null;
        }

        private static boolean isChunkInRegion(ChunkPos pos) {
            StateFlag flag = resolveFlag();
            if (flag == null) {
                return false;
            }
            World world = Bukkit.getWorld(pos.world());
            if (world == null) {
                return false;
            }
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            if (container == null) {
                return false;
            }
            RegionManager regionManager = container.get(BukkitAdapter.adapt(world));
            if (regionManager == null) {
                return false;
            }
            Map<String, ProtectedRegion> regions = regionManager.getRegions();
            if (regions == null || regions.isEmpty()) {
                return false;
            }

            int chunkMinX = pos.x() << 4;
            int chunkMaxX = chunkMinX + 15;
            int chunkMinZ = pos.z() << 4;
            int chunkMaxZ = chunkMinZ + 15;

            Integer highestPriority = null;
            StateFlag.State highestPriorityState = null;

            for (Map.Entry<String, ProtectedRegion> entry : regions.entrySet()) {
                String id = entry.getKey();
                if ("__global__".equalsIgnoreCase(id)) {
                    continue;
                }

                ProtectedRegion region = entry.getValue();
                if (region == null) {
                    continue;
                }
                BlockVector3 min = region.getMinimumPoint();
                BlockVector3 max = region.getMaximumPoint();

                int regMinX = min.x();
                int regMaxX = max.x();
                int regMinZ = min.z();
                int regMaxZ = max.z();

                if (chunkMinX <= regMaxX && chunkMaxX >= regMinX && chunkMinZ <= regMaxZ && chunkMaxZ >= regMinZ) {
                    StateFlag.State state = region.getFlag(flag);
                    if (state != null) {
                        int priority = region.getPriority();
                        if (highestPriority == null || priority > highestPriority) {
                            highestPriority = priority;
                            highestPriorityState = state;
                        } else if (priority == highestPriority && state == StateFlag.State.DENY) {
                            highestPriorityState = StateFlag.State.DENY;
                        }
                    }
                }
            }

            if (highestPriorityState != null) {
                return highestPriorityState == StateFlag.State.DENY;
            }

            ProtectedRegion globalRegion = regions.get("__global__");
            if (globalRegion != null) {
                StateFlag.State globalState = globalRegion.getFlag(flag);
                if (globalState != null) {
                    return globalState == StateFlag.State.DENY;
                }
            }

            return false;
        }
    }
}
