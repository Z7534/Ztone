package de.Z7534.ztone.claims.manager;

import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BypassManager {

    public static final String PERMISSION = "claims.admin.bypass";
    public static final String PERMISSION_AUTO_JOIN = "claims.admin.bypass.join";
    public static final String PERMISSION_BYPASS_SIT = "claims.admin.bypass.sit";

    private final Set<UUID> active = ConcurrentHashMap.newKeySet();
    private final Set<UUID> explicit = ConcurrentHashMap.newKeySet();

    public static boolean hasSitBypass(Player player) {
        return player != null && player.hasPermission(PERMISSION_BYPASS_SIT);
    }

    public boolean isActive(Player player) {
        if (player == null) return false;
        UUID uuid = player.getUniqueId();
        if (!active.contains(uuid)) {
            return false;
        }
        if (explicit.contains(uuid)) {
            return true;
        }
        if (!player.hasPermission(PERMISSION)) {
            active.remove(uuid);
            return false;
        }
        return true;
    }

    public void setActive(UUID uuid, boolean value) {
        if (value) {
            active.add(uuid);
        } else {
            active.remove(uuid);
            explicit.remove(uuid);
        }
    }

    public void setExplicitActive(UUID uuid, boolean value) {
        if (value) {
            active.add(uuid);
            explicit.add(uuid);
        } else {
            active.remove(uuid);
            explicit.remove(uuid);
        }
    }

    public boolean toggle(Player player) {
        UUID uuid = player.getUniqueId();
        if (active.remove(uuid)) {
            explicit.remove(uuid);
            return false;
        }
        active.add(uuid);
        return true;
    }

    public void reset(UUID uuid) {
        active.remove(uuid);
        explicit.remove(uuid);
    }

    public void clear() {
        active.clear();
        explicit.clear();
    }
}
