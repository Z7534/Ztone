package de.Z7534.ztone.deathchest.manager;

import de.Z7534.ztone.util.SessionBypass;

public final class DeathChestBypassManager extends SessionBypass {

    public static final String PERMISSION = "deathchest.bypass";
    public static final String PERMISSION_OTHER = "deathchest.bypass.other";
    public static final String PERMISSION_AUTO_JOIN = "deathchest.bypass.join";

    public DeathChestBypassManager() {
        super(PERMISSION, PERMISSION_AUTO_JOIN);
    }
}
