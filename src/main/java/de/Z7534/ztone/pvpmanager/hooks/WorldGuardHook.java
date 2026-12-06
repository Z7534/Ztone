package de.Z7534.ztone.pvpmanager.hooks;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import de.Z7534.ztone.pvpmanager.Pvpmanager;
import org.bukkit.Location;

public class WorldGuardHook {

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
