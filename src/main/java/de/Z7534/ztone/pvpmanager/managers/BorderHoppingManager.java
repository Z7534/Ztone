package de.Z7534.ztone.pvpmanager.managers;

import de.Z7534.ztone.claims.Claims;
import de.Z7534.ztone.claims.model.ChunkPos;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.util.Text;
import de.Z7534.ztone.pvpmanager.Pvpmanager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.util.Vector;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BorderHoppingManager {

    private static final long WARNING_COOLDOWN_MS = 2000L;
    private static final long EVICT_COOLDOWN_MS = 350L;
    private static final int NEAREST_BORDER_MAX_CHUNK_RADIUS = 4;

    private static final double[] CANDIDATE_ANGLE_OFFSETS_DEG = {
            0.0, 22.5, -22.5, 45.0, -45.0, 67.5, -67.5, 90.0, -90.0,
            112.5, -112.5, 135.0, -135.0, 157.5, -157.5, 180.0
    };

    private static final Set<Material> HAZARDOUS_BLOCKS = EnumSet.of(
            Material.LAVA, Material.FIRE, Material.SOUL_FIRE,
            Material.MAGMA_BLOCK, Material.CACTUS, Material.SWEET_BERRY_BUSH,
            Material.WITHER_ROSE, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.POWDER_SNOW
    );

    private final Pvpmanager plugin;
    private boolean enabled;
    private boolean vulnerableEnabled;
    private boolean renewCombatTag;
    private boolean pushBackEnabled;
    private double pushBackForce;
    private double targetBlocks;
    private long glideLockMillis;
    private boolean blockEnderPearl;
    private boolean removeElytra;

    private final Map<UUID, Long> glideLockUntil = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastWarningMessage = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastEvictTime = new ConcurrentHashMap<>();
    private final Set<UUID> pendingLaunch = ConcurrentHashMap.newKeySet();

    public BorderHoppingManager(Pvpmanager plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfigManager().config();
        this.vulnerableEnabled = cfg.getBoolean("Anti Border Hopping.Vulnerable.Enabled", false);
        boolean barrierEnabled = cfg.getBoolean("Anti Border Hopping.Barrier.Enabled", false);
        this.pushBackEnabled = cfg.getBoolean("Anti Border Hopping.Push Back.Enabled", true);
        this.enabled = this.vulnerableEnabled || barrierEnabled || this.pushBackEnabled;
        this.renewCombatTag = cfg.getBoolean("Anti Border Hopping.Vulnerable.Renew Combat Tag", true);
        this.pushBackForce = cfg.getDouble("Anti Border Hopping.Push Back.Force", 1.2);
        this.targetBlocks = Math.max(2.0, Math.min(25.0, cfg.getDouble("Anti Border Hopping.Push Back.Target Blocks", 10.0)));
        this.glideLockMillis = Math.max(200L, cfg.getLong("Anti Border Hopping.Push Back.Glide Lock Millis", 750L));
        this.blockEnderPearl = cfg.getBoolean("Anti Border Hopping.Push Back.Block EnderPearl", true);
        this.removeElytra = cfg.getBoolean("Anti Border Hopping.Push Back.Remove Elytra", false);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isPushBackEnabled() {
        return pushBackEnabled;
    }

    public boolean isBlockEnderPearl() {
        return blockEnderPearl;
    }

    public double getTargetBlocks() {
        return targetBlocks;
    }

    public boolean isGlideLocked(UUID uuid) {
        if (uuid == null) return false;
        Long until = glideLockUntil.get(uuid);
        if (until == null) return false;
        if (until <= System.currentTimeMillis()) {
            glideLockUntil.remove(uuid);
            return false;
        }
        return true;
    }

    public void cleanup(UUID uuid) {
        if (uuid == null) return;
        glideLockUntil.remove(uuid);
        lastWarningMessage.remove(uuid);
        lastEvictTime.remove(uuid);
        pendingLaunch.remove(uuid);
    }

    public boolean isCombatBlockedForClaim(Player player, Claim claim) {
        if (player == null || claim == null) return false;
        if (!plugin.getCombatManager().isTagged(player.getUniqueId())) return false;
        if (plugin.getOverrideManager() != null && plugin.getOverrideManager().isOverriding(player.getUniqueId())) {
            return false;
        }
        Claims claims = getClaimsModule();
        if (claims == null) return false;
        if (claims.getBypassManager() != null && claims.getBypassManager().isActive(player)) {
            return false;
        }
        var pvpBypass = claims.getPvPClaimBypass();
        if (pvpBypass != null) {
            if (pvpBypass.isPlayerBypassed(player) || pvpBypass.isClaimBypassed(claim.id())) {
                return false;
            }
        }
        return true;
    }

    public boolean isRestrictedClaim(Player player, Location loc) {
        if (player == null || loc == null || loc.getWorld() == null) return false;
        Claims claims = getClaimsModule();
        if (claims == null || claims.getClaimManager() == null) return false;
        Claim claim = claims.getClaimManager().getClaimAt(loc);
        return claim != null && isCombatBlockedForClaim(player, claim);
    }

    public boolean isWorldGuardDeniedForPlayer(Player player, Location loc) {
        if (player == null || loc == null || loc.getWorld() == null) return false;
        if (plugin.getOverrideManager() != null && plugin.getOverrideManager().isOverriding(player.getUniqueId())) {
            return false;
        }
        if (plugin.getHookManager() == null || plugin.getHookManager().worldGuard() == null
                || !plugin.getHookManager().worldGuard().isAvailable()) {
            return false;
        }
        return plugin.getHookManager().worldGuard().isPvpExplicitlyDenied(loc);
    }

    public boolean isRestrictedZone(Player player, Location loc, boolean checkClaims, boolean checkWorldGuard) {
        if (checkClaims && isRestrictedClaim(player, loc)) {
            return true;
        }
        return checkWorldGuard && isWorldGuardDeniedForPlayer(player, loc);
    }

    public boolean handleMove(PlayerMoveEvent event, boolean checkClaims, boolean checkWorldGuard) {
        if (!event.hasChangedBlock()) return false;

        Location to = event.getTo();
        if (to == null) return false;

        Player player = event.getPlayer();
        if (!plugin.getCombatManager().isTagged(player.getUniqueId())) {
            return false;
        }

        boolean toClaimRestricted = checkClaims && isRestrictedClaim(player, to);
        boolean toWgRestricted = checkWorldGuard && isEnabled() && isWorldGuardDeniedForPlayer(player, to);
        if (!toClaimRestricted && !toWgRestricted) {
            return false;
        }

        if (vulnerableEnabled && renewCombatTag) {
            plugin.getCombatManager().tag(player, null);
        }

        boolean shouldCheckWg = checkWorldGuard && isEnabled();
        Location from = event.getFrom();
        boolean fromRestricted = isRestrictedZone(player, from, checkClaims, shouldCheckWg);

        boolean wasGliding = preparePlayerForPushback(player);

        if (!fromRestricted) {
            Location safeReturn = from.clone();
            safeReturn.setYaw(to.getYaw());
            safeReturn.setPitch(to.getPitch());
            player.setMetadata("zprotect_exempt_move", new FixedMetadataValue(plugin.getPlugin(), System.currentTimeMillis() + 1500L));
            event.setTo(safeReturn);

            Vector outwardDir = computeOutwardDirection(player, safeReturn, to, checkClaims, shouldCheckWg);
            Vector launch = computeLaunchVelocity(player, outwardDir, wasGliding);
            scheduleLaunch(player, launch);
            sendWarning(player, toClaimRestricted);
            return true;
        }

        OutsideSpot spot = findNearestOutsideSpot(player, from, checkClaims, shouldCheckWg, wasGliding);
        Location safeOut = spot.location().clone();
        safeOut.setYaw(to.getYaw());
        safeOut.setPitch(to.getPitch());
        player.setMetadata("zprotect_exempt_move", new FixedMetadataValue(plugin.getPlugin(), System.currentTimeMillis() + 1500L));
        event.setTo(safeOut);

        if (!spot.farFallback()) {
            Vector outwardDir = computeOutwardDirection(player, safeOut, from, checkClaims, shouldCheckWg);
            Vector launch = computeLaunchVelocity(player, outwardDir, wasGliding);
            scheduleLaunch(player, launch);
        } else {
            scheduleZeroVelocity(player);
        }

        sendWarning(player, toClaimRestricted);
        return true;
    }

    public boolean handleZoneEntry(Player player, Location from, Location to) {
        if (!isEnabled() || !plugin.getCombatManager().isTagged(player.getUniqueId())) {
            return false;
        }
        if (vulnerableEnabled && renewCombatTag) {
            plugin.getCombatManager().tag(player, null);
        }
        if (pushBackEnabled) {
            boolean wasGliding = preparePlayerForPushback(player);
            boolean isClaim = isRestrictedClaim(player, to);
            Vector outwardDir = computeOutwardDirection(player, from, to, true, true);
            Vector launch = computeLaunchVelocity(player, outwardDir, wasGliding);
            scheduleLaunch(player, launch);
            sendWarning(player, isClaim);
            return true;
        }
        return false;
    }

    public void launchPlayerAwayFromClaim(Player player, Location outsideFrom, Location insideTo) {
        if (player == null || !player.isOnline()) return;
        if (!plugin.getCombatManager().isTagged(player.getUniqueId())) return;

        boolean wasGliding = preparePlayerForPushback(player);
        Location origin = outsideFrom != null ? outsideFrom : player.getLocation();

        if (isRestrictedZone(player, origin, true, isEnabled())) {
            OutsideSpot spot = findNearestOutsideSpot(player, origin, true, isEnabled(), wasGliding);
            Location safeOut = spot.location().clone();
            safeOut.setYaw(player.getLocation().getYaw());
            safeOut.setPitch(player.getLocation().getPitch());
            safeTeleport(player, safeOut);
            if (!spot.farFallback()) {
                Vector outwardDir = computeOutwardDirection(player, safeOut, origin, true, isEnabled());
                scheduleLaunch(player, computeLaunchVelocity(player, outwardDir, wasGliding));
            } else {
                scheduleZeroVelocity(player);
            }
        } else {
            Vector outwardDir = computeOutwardDirection(player, origin, insideTo, true, isEnabled());
            scheduleLaunch(player, computeLaunchVelocity(player, outwardDir, wasGliding));
        }

        sendWarning(player, true);
    }

    public void evictAndPushFromClaim(Player player, Claim claim) {
        if (player == null || !player.isOnline() || player.isDead()) return;
        if (claim == null || !isCombatBlockedForClaim(player, claim)) return;

        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastEvict = lastEvictTime.get(uuid);
        if (lastEvict != null && (now - lastEvict) < EVICT_COOLDOWN_MS) {
            return;
        }
        lastEvictTime.put(uuid, now);

        boolean wasGliding = preparePlayerForPushback(player);
        Location origin = player.getLocation();
        boolean checkWg = isEnabled();

        OutsideSpot spot = findNearestOutsideSpot(player, origin, true, checkWg, wasGliding);
        Location safeOut = spot.location().clone();
        safeOut.setYaw(origin.getYaw());
        safeOut.setPitch(origin.getPitch());

        safeTeleport(player, safeOut);

        if (!spot.farFallback()) {
            Vector outwardDir = computeOutwardDirection(player, safeOut, origin, true, checkWg);
            Vector launch = computeLaunchVelocity(player, outwardDir, wasGliding);
            scheduleLaunch(player, launch);
        } else {
            scheduleZeroVelocity(player);
        }

        sendWarning(player, true);
    }

    public void evictIfStuckInClaim(Player player) {
        if (player == null || !player.isOnline() || player.isDead()) return;
        if (pendingLaunch.contains(player.getUniqueId())) return;
        Claims claims = getClaimsModule();
        if (claims == null || claims.getClaimManager() == null) return;
        Claim claim = claims.getClaimManager().getClaimAt(player.getLocation());
        if (claim != null && isCombatBlockedForClaim(player, claim)) {
            evictAndPushFromClaim(player, claim);
        }
    }

    public boolean safeTeleport(Player player, Location target) {
        if (player == null || target == null) return false;
        UUID uuid = player.getUniqueId();
        CombatManager cm = plugin.getCombatManager();
        boolean hadBypass = cm != null && cm.hasTeleportBypass(uuid);
        if (cm != null && !hadBypass) {
            cm.setTeleportBypass(uuid, true);
        }
        try {
            return player.teleport(target);
        } finally {
            if (cm != null && !hadBypass) {
                cm.setTeleportBypass(uuid, false);
            }
        }
    }

    public boolean preparePlayerForPushback(Player player) {
        boolean wasGliding = player.isGliding();
        if (player.isInsideVehicle()) {
            player.leaveVehicle();
        }
        if (wasGliding) {
            player.setGliding(false);
        }
        removeAttachedFireworks(player);
        plugin.getPlugin().stopExternalStoneSit(player);
        if (removeElytra) {
            unequipElytra(player);
        }
        glideLockUntil.put(player.getUniqueId(), System.currentTimeMillis() + glideLockMillis);
        player.setFallDistance(0f);
        return wasGliding;
    }

    public void removeAttachedFireworks(Player player) {
        if (player == null || !player.isOnline()) return;
        UUID uuid = player.getUniqueId();
        try {
            for (Entity nearby : player.getNearbyEntities(4.0, 4.0, 4.0)) {
                if (nearby instanceof Firework firework) {
                    Entity attached = firework.getAttachedTo();
                    if (attached != null && uuid.equals(attached.getUniqueId())) {
                        firework.remove();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void unequipElytra(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack chest = inv.getChestplate();
        if (chest != null && chest.getType() == Material.ELYTRA) {
            inv.setChestplate(null);
            Map<Integer, ItemStack> leftover = inv.addItem(chest);
            for (ItemStack rest : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), rest);
            }
        }
    }

    private void scheduleLaunch(Player player, Vector launchVelocity) {
        UUID uuid = player.getUniqueId();
        if (!pendingLaunch.add(uuid)) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin.getPlugin(), () -> {
            pendingLaunch.remove(uuid);
            if (!player.isOnline() || player.isDead()) {
                return;
            }
            if (player.isGliding()) {
                player.setGliding(false);
            }
            removeAttachedFireworks(player);
            player.setFallDistance(0f);
            player.setVelocity(launchVelocity);
        });
    }

    private void scheduleZeroVelocity(Player player) {
        UUID uuid = player.getUniqueId();
        if (!pendingLaunch.add(uuid)) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin.getPlugin(), () -> {
            pendingLaunch.remove(uuid);
            if (!player.isOnline() || player.isDead()) {
                return;
            }
            if (player.isGliding()) {
                player.setGliding(false);
            }
            removeAttachedFireworks(player);
            player.setFallDistance(0f);
            player.setVelocity(new Vector(0, 0, 0));
        });
    }

    public Vector computeLaunchVelocity(Player player, Vector horizontalDir, boolean wasGliding) {
        double blocks = this.targetBlocks;
        boolean inLiquid = player.isInWater() || player.isInLava();
        boolean airborne = wasGliding || (!inLiquid && isHighAboveGround(player));

        double horizSpeed;
        double vertSpeed;
        if (inLiquid) {
            horizSpeed = blocks / 5.4;
            vertSpeed = 0.55;
        } else if (airborne) {
            horizSpeed = blocks / 8.8;
            vertSpeed = 0.35;
        } else {
            horizSpeed = blocks / 7.1;
            vertSpeed = 0.52;
        }

        horizSpeed = Math.max(0.35, Math.min(3.5, horizSpeed));

        Vector dir = horizontalDir.clone();
        dir.setY(0);
        if (dir.lengthSquared() < 1.0E-6) {
            dir = new Vector(1, 0, 0);
        } else {
            dir.normalize();
        }
        return new Vector(dir.getX() * horizSpeed, vertSpeed, dir.getZ() * horizSpeed);
    }

    private boolean isHighAboveGround(Player player) {
        Location loc = player.getLocation();
        World world = loc.getWorld();
        if (world == null) return false;
        int bx = loc.getBlockX();
        int by = loc.getBlockY();
        int bz = loc.getBlockZ();
        int minY = world.getMinHeight();
        for (int dy = 1; dy <= 3; dy++) {
            if (by - dy < minY) return false;
            if (!world.getBlockAt(bx, by - dy, bz).isPassable()) {
                return false;
            }
        }
        return true;
    }
    private Vector computeOutwardDirection(Player player, Location outsideOrigin, Location insidePoint,
                                           boolean checkClaims, boolean checkWorldGuard) {
        Vector primary = computePrimaryOutwardNormal(player, outsideOrigin, insidePoint, checkClaims, checkWorldGuard);
        if (outsideOrigin == null || outsideOrigin.getWorld() == null) {
            return primary;
        }

        World world = outsideOrigin.getWorld();
        double baseAngle = Math.atan2(primary.getZ(), primary.getX());
        double sampleStep = Math.max(1.5, targetBlocks / 5.0);
        int samples = 5;

        double bestScore = Double.NEGATIVE_INFINITY;
        Vector bestDir = primary;

        for (double offsetDeg : CANDIDATE_ANGLE_OFFSETS_DEG) {
            double angle = baseAngle + Math.toRadians(offsetDeg);
            double cx = Math.cos(angle);
            double cz = Math.sin(angle);

            double score = Math.cos(Math.toRadians(offsetDeg)) * 2.5;
            boolean blockedNear = false;

            for (int i = 1; i <= samples; i++) {
                double dist = sampleStep * i;
                Location probe = new Location(world,
                        outsideOrigin.getX() + cx * dist,
                        outsideOrigin.getY(),
                        outsideOrigin.getZ() + cz * dist);
                if (isRestrictedZone(player, probe, checkClaims, checkWorldGuard)) {
                    if (i == 1) {
                        blockedNear = true;
                        score -= 100.0;
                    } else {
                        score -= (samples - i + 1) * 12.0;
                    }
                    break;
                } else {
                    score += 6.0;
                }
            }

            if (!blockedNear) {
                int bx = (int) Math.floor(outsideOrigin.getX() + cx * 1.5);
                int bz = (int) Math.floor(outsideOrigin.getZ() + cz * 1.5);
                int by = outsideOrigin.getBlockY();
                if (world.isChunkLoaded(bx >> 4, bz >> 4)) {
                    Block feet = world.getBlockAt(bx, by, bz);
                    Block head = world.getBlockAt(bx, by + 1, bz);
                    if (feet.isPassable() && head.isPassable()
                            && !HAZARDOUS_BLOCKS.contains(feet.getType())
                            && !HAZARDOUS_BLOCKS.contains(head.getType())) {
                        score += 3.0;
                    }
                }
            }

            if (score > bestScore) {
                bestScore = score;
                bestDir = new Vector(cx, 0, cz);
            }
        }

        return bestDir.normalize();
    }

    private Vector computePrimaryOutwardNormal(Player player, Location outsideOrigin, Location insidePoint,
                                               boolean checkClaims, boolean checkWorldGuard) {
        if (outsideOrigin != null && insidePoint != null
                && outsideOrigin.getWorld() != null
                && outsideOrigin.getWorld().equals(insidePoint.getWorld())) {
            int outChunkX = outsideOrigin.getBlockX() >> 4;
            int outChunkZ = outsideOrigin.getBlockZ() >> 4;
            int inChunkX = insidePoint.getBlockX() >> 4;
            int inChunkZ = insidePoint.getBlockZ() >> 4;

            int dcx = outChunkX - inChunkX;
            int dcz = outChunkZ - inChunkZ;

            if (checkClaims && (dcx != 0 || dcz != 0)) {
                int sx = Integer.signum(dcx);
                int sz = Integer.signum(dcz);
                if (sx != 0 && sz != 0) {
                    World world = outsideOrigin.getWorld();
                    boolean xAdjRestricted = isChunkRestricted(player, world, inChunkX + sx, inChunkZ, checkClaims, checkWorldGuard);
                    boolean zAdjRestricted = isChunkRestricted(player, world, inChunkX, inChunkZ + sz, checkClaims, checkWorldGuard);
                    if (xAdjRestricted && !zAdjRestricted) {
                        return new Vector(0, 0, sz);
                    }
                    if (zAdjRestricted && !xAdjRestricted) {
                        return new Vector(sx, 0, 0);
                    }
                    return new Vector(sx, 0, sz).normalize();
                }
                return new Vector(sx, 0, sz);
            }

            double dx = outsideOrigin.getX() - insidePoint.getX();
            double dz = outsideOrigin.getZ() - insidePoint.getZ();
            double lenSq = dx * dx + dz * dz;
            if (lenSq > 1.0E-6) {
                double len = Math.sqrt(lenSq);
                return new Vector(dx / len, 0, dz / len);
            }
        }

        Vector look = player.getLocation().getDirection();
        look.setY(0);
        if (look.lengthSquared() > 1.0E-6) {
            return look.normalize().multiply(-1);
        }
        return new Vector(1, 0, 0);
    }

    private boolean isChunkRestricted(Player player, World world, int chunkX, int chunkZ,
                                      boolean checkClaims, boolean checkWorldGuard) {
        if (checkClaims) {
            Claims claims = getClaimsModule();
            if (claims != null && claims.getClaimManager() != null) {
                Claim claim = claims.getClaimManager().getClaimAt(new ChunkPos(world.getName(), chunkX, chunkZ));
                if (claim != null && isCombatBlockedForClaim(player, claim)) {
                    return true;
                }
            }
        }
        if (checkWorldGuard) {
            Location center = new Location(world, (chunkX << 4) + 8.0, player.getLocation().getY(), (chunkZ << 4) + 8.0);
            if (isWorldGuardDeniedForPlayer(player, center)) {
                return true;
            }
        }
        return false;
    }

    private record OutsideSpot(Location location, boolean farFallback) {
    }

    private OutsideSpot findNearestOutsideSpot(Player player, Location insideLoc,
                                               boolean checkClaims, boolean checkWorldGuard,
                                               boolean airbornePreferred) {
        World world = insideLoc.getWorld();
        if (world == null) {
            return new OutsideSpot(insideLoc, true);
        }

        double px = insideLoc.getX();
        double pz = insideLoc.getZ();
        int centerCx = insideLoc.getBlockX() >> 4;
        int centerCz = insideLoc.getBlockZ() >> 4;

        Location bestLocation = null;
        double bestDistSq = Double.MAX_VALUE;

        for (int r = 1; r <= NEAREST_BORDER_MAX_CHUNK_RADIUS; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;

                    int ncx = centerCx + dx;
                    int ncz = centerCz + dz;

                    if (checkClaims && isChunkRestricted(player, world, ncx, ncz, true, false)) {
                        continue;
                    }

                    double minX = (ncx << 4) + 0.8;
                    double maxX = (ncx << 4) + 15.2;
                    double minZ = (ncz << 4) + 0.8;
                    double maxZ = (ncz << 4) + 15.2;

                    double candX = Math.max(minX, Math.min(px, maxX));
                    double candZ = Math.max(minZ, Math.min(pz, maxZ));

                    double distSq = (candX - px) * (candX - px) + (candZ - pz) * (candZ - pz);
                    if (distSq >= bestDistSq) continue;

                    Location probe = new Location(world, candX, insideLoc.getY(), candZ);
                    if (checkWorldGuard && isWorldGuardDeniedForPlayer(player, probe)) {
                        continue;
                    }

                    Location safe = resolveSafeY(world, candX, insideLoc.getY(), candZ, airbornePreferred || !player.isOnGround());
                    if (safe != null) {
                        bestDistSq = distSq;
                        bestLocation = safe;
                    }
                }
            }
            if (bestLocation != null) {
                return new OutsideSpot(bestLocation, false);
            }
        }

        Claims claims = getClaimsModule();
        if (claims != null && claims.getBanEnforcer() != null && claims.getBanEnforcer().getSafeSpotFinder() != null) {
            int searchRadius = claims.getConfigManager() != null ? claims.getConfigManager().banSafeSpotRadius() : 50;
            Optional<Location> safe = claims.getBanEnforcer().getSafeSpotFinder().findSafeSpot(
                    insideLoc,
                    chunkPos -> isChunkRestricted(player, world, chunkPos.x(), chunkPos.z(), checkClaims, checkWorldGuard),
                    searchRadius
            );
            if (safe.isPresent()) {
                return new OutsideSpot(safe.get(), true);
            }
        }

        return new OutsideSpot(world.getSpawnLocation(), true);
    }

    private Location resolveSafeY(World world, double x, double preferredY, double z, boolean allowMidAir) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
            world.loadChunk(bx >> 4, bz >> 4);
        }

        int py = (int) Math.floor(preferredY);
        int minY = world.getMinHeight() + 1;
        int maxY = world.getMaxHeight() - 2;
        py = Math.max(minY, Math.min(maxY, py));

        if (allowMidAir) {
            Block feet = world.getBlockAt(bx, py, bz);
            Block head = world.getBlockAt(bx, py + 1, bz);
            if (isSafeAir(feet) && isSafeAir(head)) {
                return new Location(world, x, preferredY, z);
            }
        }

        int[] offsets = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5};
        for (int dy : offsets) {
            int y = py + dy;
            if (y < minY || y > maxY) continue;
            if (isStandable(world, bx, y, bz)) {
                return new Location(world, x, y, z);
            }
        }

        if (world.getEnvironment() == World.Environment.NETHER) {
            for (int y = Math.min(115, maxY); y >= Math.max(32, minY); y--) {
                if (isStandable(world, bx, y, bz)) {
                    return new Location(world, x, y, z);
                }
            }
            return null;
        }

        Block highest = world.getHighestBlockAt(bx, bz);
        int topY = highest.getY();
        if (topY >= minY && topY <= maxY && isSafeFloor(highest)) {
            Block a1 = world.getBlockAt(bx, topY + 1, bz);
            Block a2 = world.getBlockAt(bx, topY + 2, bz);
            if (isSafeAir(a1) && isSafeAir(a2)) {
                return new Location(world, x, topY + 1.0, z);
            }
        }

        if (allowMidAir) {
            int fallbackY = Math.min(maxY, Math.max(py, topY + 2));
            Block f1 = world.getBlockAt(bx, fallbackY, bz);
            Block f2 = world.getBlockAt(bx, fallbackY + 1, bz);
            if (isSafeAir(f1) && isSafeAir(f2)) {
                return new Location(world, x, fallbackY, z);
            }
        }

        return null;
    }

    private boolean isStandable(World world, int x, int y, int z) {
        Block floor = world.getBlockAt(x, y - 1, z);
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        return isSafeFloor(floor) && isSafeAir(feet) && isSafeAir(head);
    }

    private boolean isSafeFloor(Block block) {
        Material type = block.getType();
        return type.isSolid() && !HAZARDOUS_BLOCKS.contains(type);
    }

    private boolean isSafeAir(Block block) {
        Material type = block.getType();
        return block.isPassable() && !block.isLiquid() && !HAZARDOUS_BLOCKS.contains(type);
    }

    public void sendWarning(Player player, boolean isClaim) {
        long now = System.currentTimeMillis();
        Long last = lastWarningMessage.get(player.getUniqueId());
        if (last != null && (now - last) < WARNING_COOLDOWN_MS) {
            return;
        }
        lastWarningMessage.put(player.getUniqueId(), now);

        if (isClaim) {
            Claims claims = getClaimsModule();
            if (claims != null && claims.getConfigManager() != null) {
                String msg = claims.getConfigManager().message("cannot-enter-combat");
                if (msg == null || msg.isBlank() || msg.equals("cannot-enter-combat")) {
                    msg = "<red>ᴅᴜ ʙɪꜱᴛ ɪᴍ ᴋᴀᴍᴘꜰ! ᴅᴜ ᴋᴀɴɴꜱᴛ ᴋᴇɪɴᴇ ᴄʟᴀɪᴍꜱ ʙᴇᴛʀᴇᴛᴇɴ.</red>";
                }
                player.sendMessage(Text.line(claims.getConfigManager().prefix() + msg));
                return;
            }
        }
        plugin.getMessageDispatcher().send(player, "Pushback_Warning");
    }

    private Claims getClaimsModule() {
        if (plugin.getPlugin() == null || plugin.getPlugin().getConfigManager() == null) {
            return null;
        }
        if (!plugin.getPlugin().getConfigManager().isClaimsEnabled()) {
            return null;
        }
        return plugin.getPlugin().getClaims();
    }
}
