package de.Z7534.ztone.claims.manager;

import de.Z7534.ztone.util.SessionBypass;
import org.bukkit.entity.Player;

public final class BypassManager extends SessionBypass {

    public static final String PERMISSION = "claims.admin.bypass";
    public static final String PERMISSION_AUTO_JOIN = "claims.admin.bypass.join";
    public static final String PERMISSION_BYPASS_SIT = "claims.admin.bypass.sit";

    public BypassManager() {
        super(PERMISSION, PERMISSION_AUTO_JOIN);
    }

    public static boolean hasSitBypass(Player player) {
        return player != null && player.hasPermission(PERMISSION_BYPASS_SIT);
    }
}
