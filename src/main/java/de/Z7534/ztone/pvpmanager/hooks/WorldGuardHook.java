package de.Z7534.ztone.pvpmanager.hooks;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import de.Z7534.ztone.pvpmanager.Pvpmanager;
import org.bukkit.Bukkit;
import org.bukkit.Location;

public class WorldGuardHook {

    public static final String FORCE_PVP_FLAG_NAME = "force-pvp";
    public static Object FORCE_PVP_FLAG;

    public enum PvpState {
        ALLOW, DENY, UNDEFINED
    }

    private final Pvpmanager plugin;
    private final boolean available;
    private boolean queryFailureLogged;

    public WorldGuardHook(Pvpmanager plugin) {
        this.plugin = plugin;
        boolean found;
        try {
            Class.forName("com.sk89q.worldguard.WorldGuard");
            found = true;
        } catch (ClassNotFoundException exception) {
            found = false;
        }
        this.available = found;
    }

    public boolean isAvailable() {
        return available;
    }

    public static void registerForcePvpFlag() {
        try {
            Class.forName("com.sk89q.worldguard.WorldGuard");
            Bridge.registerForcePvpFlag();
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable t) {
            if (FORCE_PVP_FLAG == null) {
                Bukkit.getLogger().warning("[Ztone] Fehler beim Registrieren des WorldGuard-Flags 'force-pvp': " + t.getMessage());
            }
        }
    }

    public boolean isForcePvpAllowed(Location location) {
        if (!available || location == null || location.getWorld() == null) {
            return false;
        }
        try {
            return Bridge.queryForcePvpState(location) == PvpState.ALLOW;
        } catch (Throwable throwable) {
            logQueryFailureOnce(throwable);
            return false;
        }
    }

    public PvpState queryPvpState(Location location) {
        if (!available || location == null || location.getWorld() == null) {
            return PvpState.UNDEFINED;
        }
        try {
            return Bridge.queryPvpState(location);
        } catch (Throwable throwable) {
            logQueryFailureOnce(throwable);
            return PvpState.UNDEFINED;
        }
    }

    private void logQueryFailureOnce(Throwable throwable) {
        if (queryFailureLogged) {
            return;
        }
        queryFailureLogged = true;
        plugin.getLogger().warning("WorldGuard-pvp-Flag-Abfrage fehlgeschlagen (" + throwable + ") - "
                + "PvPManager verhaelt sich bis zum Neustart so, als waere an der jeweiligen Position kein Flag gesetzt "
                + "(weitere Fehler dieser Art werden nicht mehr geloggt).");
    }

    public boolean isPvpForceAllowed(Location location) {
        return queryPvpState(location) == PvpState.ALLOW;
    }

    public boolean isPvpExplicitlyDenied(Location location) {
        return queryPvpState(location) == PvpState.DENY;
    }

    private static final class Bridge {

        private static StateFlag forcePvpFlag;

        private static void registerForcePvpFlag() {
            FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
            Flag<?> existing = registry.get(FORCE_PVP_FLAG_NAME);
            if (existing instanceof StateFlag sf) {
                forcePvpFlag = sf;
                FORCE_PVP_FLAG = sf;
                return;
            }

            try {
                StateFlag flag = new StateFlag(FORCE_PVP_FLAG_NAME, false);
                registry.register(flag);
                forcePvpFlag = flag;
                FORCE_PVP_FLAG = flag;
                Bukkit.getLogger().info("[Ztone] WorldGuard Custom-Flag 'force-pvp' erfolgreich registriert (Default: DENY/aus)!");
            } catch (Throwable t) {
                Flag<?> fallback = registry.get(FORCE_PVP_FLAG_NAME);
                if (fallback instanceof StateFlag sf) {
                    forcePvpFlag = sf;
                    FORCE_PVP_FLAG = sf;
                } else {
                    throw t;
                }
            }
        }

        private static StateFlag resolveForcePvpFlag() {
            if (forcePvpFlag != null) {
                return forcePvpFlag;
            }
            if (FORCE_PVP_FLAG instanceof StateFlag sf) {
                forcePvpFlag = sf;
                return sf;
            }
            Flag<?> existing = WorldGuard.getInstance().getFlagRegistry().get(FORCE_PVP_FLAG_NAME);
            if (existing instanceof StateFlag sf) {
                forcePvpFlag = sf;
                FORCE_PVP_FLAG = sf;
                return sf;
            }
            return null;
        }

        private static PvpState queryForcePvpState(Location location) {
            StateFlag flag = resolveForcePvpFlag();
            if (flag == null) {
                return PvpState.UNDEFINED;
            }
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            if (container == null) {
                return PvpState.UNDEFINED;
            }
            RegionQuery query = container.createQuery();
            StateFlag.State state = query.queryState(BukkitAdapter.adapt(location), null, flag);
            if (state == null) {
                return PvpState.UNDEFINED;
            }
            return switch (state) {
                case ALLOW -> PvpState.ALLOW;
                case DENY -> PvpState.DENY;
            };
        }

        private static PvpState queryPvpState(Location location) {
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            if (container == null) {
                return PvpState.UNDEFINED;
            }
            RegionQuery query = container.createQuery();
            StateFlag.State state = query.queryState(BukkitAdapter.adapt(location), null, Flags.PVP);
            if (state == null) {
                return PvpState.UNDEFINED;
            }
            return switch (state) {
                case ALLOW -> PvpState.ALLOW;
                case DENY -> PvpState.DENY;
            };
        }
    }
}
