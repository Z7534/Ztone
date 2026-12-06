package de.Z7534.ztone.dragonegg.manager;

import de.Z7534.ztone.util.SessionBypass;

public final class DragonEggBypassManager extends SessionBypass {

    public static final String PERMISSION = "dragonegg.bypass";
    public static final String PERMISSION_OTHER = "dragonegg.bypass.other";
    public static final String PERMISSION_AUTO_JOIN = "dragonegg.bypass.join";

    public DragonEggBypassManager() {
        super(PERMISSION, PERMISSION_AUTO_JOIN);
    }
}
