package de.Z7534.ztone.stonesit.util;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.claims.Claims;
import de.Z7534.ztone.claims.manager.BypassManager;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.ClaimPermission;
import de.Z7534.ztone.stonesit.config.StoneSitConfig;
import de.Z7534.ztone.stonesit.hook.WorldGuardHook;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class EnvironmentUtil {

    private final Ztone plugin;
    private final StoneSitConfig config;
    private final WorldGuardHook worldGuardHook;

    public EnvironmentUtil(Ztone plugin, StoneSitConfig config, WorldGuardHook worldGuardHook) {
        this.plugin = plugin;
        this.config = config;
        this.worldGuardHook = worldGuardHook;
    }

    public boolean isWorldGuardAvailable() {
        return worldGuardHook != null && worldGuardHook.isAvailable();
    }

    public boolean isEntityInAllowedWorld(Entity entity) {
        if (hasPermission(entity, "stonesit.bypass.world", "stonesit.bypass.*", "GSit.ByPass.World", "GSit.ByPass.*")) {
            return true;
        }
        String worldName = entity.getWorld().getName().toLowerCase(Locale.ROOT);
        if (config.getWorldBlacklist().contains(worldName)) {
            return false;
        }
        if (!config.getWorldWhitelist().isEmpty() && !config.getWorldWhitelist().contains(worldName)) {
            return false;
        }
        return true;
    }

    public boolean canUseInWorldGuard(Location location, Player player) {
        if (worldGuardHook == null || !worldGuardHook.isAvailable()) {
            return true;
        }
        if (player != null && hasPermission(player, "stonesit.bypass.region", "stonesit.bypass.*", "GSit.ByPass.Region", "GSit.ByPass.*")) {
            return true;
        }
        return worldGuardHook.canSit(location, player);
    }

    public boolean canUseInLocation(Location location, Player player) {
        Claims claimsModule = plugin.getClaims();
        if (claimsModule != null && plugin.getConfigManager() != null && plugin.getConfigManager().isClaimsEnabled()) {
            boolean hasStaffClaimBypass = claimsModule.getBypassManager() != null && claimsModule.getBypassManager().isActive(player);
            if (!hasStaffClaimBypass) {
                var claimManager = claimsModule.getClaimManager();
                if (claimManager != null) {
                    Claim claim = claimManager.getClaimAt(location);
                    if (claim != null) {
                        if (claim.isBanned(player.getUniqueId())) {
                            return false;
                        }
                        boolean bypassClaimSit = player.hasPermission(BypassManager.PERMISSION_BYPASS_SIT)
                                || hasPermission(player, "stonesit.bypass.region", "stonesit.bypass.*", "GSit.ByPass.Region", "GSit.ByPass.*");
                        if (!bypassClaimSit) {
                            if (!claim.hasPermission(player.getUniqueId(), ClaimPermission.SIT)) {
                                return false;
                            }
                            if (config.isTrustedRegionOnly()) {
                                boolean trusted = claim.isOwnerOrManager(player.getUniqueId())
                                        || claim.isTrusted(player.getUniqueId())
                                        || (claim.isClanTrustEnabled() && plugin.isSameClan(claim.owner(), player.getUniqueId()))
                                        || (claim.isAllyTrustEnabled() && plugin.isAlly(claim.owner(), player.getUniqueId()));
                                if (!trusted) {
                                    return false;
                                }
                            }
                        }
                    }
                }
            }
        }
        return canUseInWorldGuard(location, player);
    }

    public static boolean hasPermission(org.bukkit.permissions.Permissible permissible, String... permissions) {
        if (permissible.hasPermission("stonesit.*") || permissible.hasPermission("stonesit.admin") || permissible.hasPermission("GSit.*")) {
            return true;
        }
        for (String perm : permissions) {
            if (permissible.hasPermission(perm)) {
                return true;
            }
        }
        return false;
    }
}
