package de.Z7534.ztone.claims.manager;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.claims.config.ConfigManager;
import de.Z7534.ztone.claims.model.ChunkPos;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BanEnforcer {

    static final long EVICT_COOLDOWN_MS = 1000L;
    static final long CONSECUTIVE_WINDOW_MS = 5000L;
    static final int MAX_CONSECUTIVE_EVICTS = 3;

    private final ConfigManager config;
    private final SafeSpotFinder safeSpotFinder;
    private final BypassManager bypass;
    private final ClaimManager claimManager;

    private final Set<UUID> evicting = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> lastEvictMs = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> consecutiveEvicts = new ConcurrentHashMap<>();

    private volatile String cachedEvictRaw;
    private volatile Component cachedEvictComponent;

    public BanEnforcer(ConfigManager config, SafeSpotFinder safeSpotFinder, BypassManager bypass) {
        this(config, safeSpotFinder, bypass, null);
    }

    public BanEnforcer(ConfigManager config, SafeSpotFinder safeSpotFinder, BypassManager bypass, ClaimManager claimManager) {
        this.config = config;
        this.safeSpotFinder = safeSpotFinder;
        this.bypass = bypass;
        this.claimManager = claimManager;
    }

    public SafeSpotFinder getSafeSpotFinder() {
        return safeSpotFinder;
    }

    public boolean isEvicting(UUID uuid) {
        return uuid != null && evicting.contains(uuid);
    }

    public void handleQuit(UUID uuid) {
        if (uuid == null) return;
        evicting.remove(uuid);
        lastEvictMs.remove(uuid);
        consecutiveEvicts.remove(uuid);
    }

    public void handleBan(Claim claim, UUID target, String issuerName) {
        Player online = Bukkit.getPlayer(target);
        if (online == null) return;

        if (bypass.isActive(online)) {
            online.sendMessage(Text.line(config.prefix() + config.message("banned-bypass-notice"),
                    Map.of("spieler", issuerName)));
            return;
        }

        ChunkPos pos = new ChunkPos(online.getLocation().getWorld().getName(),
                online.getLocation().getBlockX() >> 4, online.getLocation().getBlockZ() >> 4);
        if (!claim.chunks().contains(pos)) return;

        evict(online, claim);
    }

    public void handleBanAll(Claim claim, String issuerName) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (claim.isBanned(online.getUniqueId())) {
                if (bypass.isActive(online)) {
                    online.sendMessage(Text.line(config.prefix() + config.message("banned-bypass-notice"),
                            Map.of("spieler", issuerName)));
                    continue;
                }
                ChunkPos pos = new ChunkPos(online.getLocation().getWorld().getName(),
                        online.getLocation().getBlockX() >> 4, online.getLocation().getBlockZ() >> 4);
                if (claim.chunks().contains(pos)) {
                    evict(online, claim);
                }
            }
        }
    }

    public Optional<Location> findSafeSpotOutside(Location loc, Claim claim) {
        return safeSpotFinder.findSafeSpot(loc, claim, config.banSafeSpotRadius());
    }

    public Optional<Location> findSafeSpotOutside(Player player, Location loc, Claim claim) {
        if (player == null || loc == null) {
            return Optional.empty();
        }
        return safeSpotFinder.findSafeSpot(loc,
                chunk -> isChunkRestrictedForPlayer(player, chunk, claim),
                config.banSafeSpotRadius());
    }

    public Location getGuaranteedSafeSpawn(Player player, World world) {
        if (world == null) return null;
        Location spawn = world.getSpawnLocation();
        if (player == null || !isLocationRestrictedForPlayer(player, spawn, null)) {
            return spawn;
        }
        int fallbackRadius = Math.max(config.banSafeSpotRadius(), 64);
        return safeSpotFinder.findSafeSpot(spawn,
                chunk -> isChunkRestrictedForPlayer(player, chunk, null),
                fallbackRadius).orElse(null);
    }

    public void evict(Player online, Claim claim) {
        if (online == null || !online.isOnline()) return;
        UUID uuid = online.getUniqueId();

        // 1. Re-Entrancy-Guard verhindert rekursive Teleport-Schleifen
        if (!evicting.add(uuid)) {
            return;
        }

        try {
            long now = System.currentTimeMillis();
            long last = lastEvictMs.getOrDefault(uuid, 0L);

            // 2. Cooldown (max. 1 Evict pro Sekunde pro Spieler)
            if (now - last < EVICT_COOLDOWN_MS) {
                return;
            }
            lastEvictMs.put(uuid, now);

            // 3. Endlosschleifen-Erkennung & Eskalation auf sicheren Spawn
            int attempts = (last > 0L && (now - last) < CONSECUTIVE_WINDOW_MS)
                    ? consecutiveEvicts.merge(uuid, 1, Integer::sum)
                    : 1;
            consecutiveEvicts.put(uuid, attempts);

            Location target;
            if (attempts >= MAX_CONSECUTIVE_EVICTS) {
                target = getGuaranteedSafeSpawn(online, online.getWorld());
                Ztone ztone = Ztone.getInstance();
                if (ztone != null) {
                    ztone.getLogger().warning("[BanEnforcer] Evict-Loop bei " + online.getName()
                            + " erkannt (" + attempts + " Versuche). Nutze Safe-Spawn Fallback.");
                }
            } else {
                target = findSafeSpotOutside(online, online.getLocation(), claim).orElse(null);
                if (target == null || isLocationRestrictedForPlayer(online, target, claim)) {
                    target = getGuaranteedSafeSpawn(online, online.getWorld());
                }
            }

            if (target == null) {
                Ztone ztone = Ztone.getInstance();
                if (ztone != null) {
                    ztone.getLogger().severe("[BanEnforcer] Kein sicheres Evict-Ziel fuer "
                            + online.getName() + " gefunden - breche Evict ab!");
                }
                return;
            }

            if (online.isInsideVehicle()) {
                online.leaveVehicle();
            }
            if (online.isGliding()) {
                online.setGliding(false);
            }
            online.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
            Ztone ztone = Ztone.getInstance();
            if (ztone != null) {
                ztone.stopExternalStoneSit(online);
            }

            boolean teleported = teleportBypassingCombat(online, target);
            online.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
            online.setGliding(false);

            if (teleported) {
                online.sendMessage(getEvictMessage());
            }
        } finally {
            evicting.remove(uuid);
        }
    }

    private Component getEvictMessage() {
        String raw = config.prefix() + config.message("banned-teleported");
        Component cached = cachedEvictComponent;
        if (cached != null && raw.equals(cachedEvictRaw)) {
            return cached;
        }
        Component parsed = Text.line(raw);
        cachedEvictRaw = raw;
        cachedEvictComponent = parsed;
        return parsed;
    }

    private boolean isLocationRestrictedForPlayer(Player player, Location loc, Claim excludedClaim) {
        if (loc == null || loc.getWorld() == null) return false;
        ChunkPos chunk = new ChunkPos(loc.getWorld().getName(), loc.getBlockX() >> 4, loc.getBlockZ() >> 4);
        return isChunkRestrictedForPlayer(player, chunk, excludedClaim);
    }

    private boolean isChunkRestrictedForPlayer(Player player, ChunkPos chunk, Claim excludedClaim) {
        if (excludedClaim != null && excludedClaim.chunks().contains(chunk)) {
            return true;
        }
        ClaimManager cm = resolveClaimManager();
        if (cm == null) return false;
        Claim other = cm.getClaimAt(chunk);
        if (other == null) return false;
        return isClaimRestrictedForPlayer(player, other);
    }

    private boolean isClaimRestrictedForPlayer(Player player, Claim claim) {
        if (player == null || claim == null) return false;
        if (bypass != null && bypass.isActive(player)) return false;
        if (claim.isBanned(player.getUniqueId())) {
            return true;
        }
        Ztone ztone = Ztone.getInstance();
        if (ztone == null) return false;
        if (ztone.isDragonEggBlockingClaim(player)) {
            return true;
        }
        if (ztone.getPvpManager() != null && ztone.getPvpManager().getCombatManager() != null
                && ztone.getPvpManager().getCombatManager().isTagged(player.getUniqueId())) {
            if (ztone.getPvpManager().getOverrideManager() != null
                    && ztone.getPvpManager().getOverrideManager().isOverriding(player.getUniqueId())) {
                return false;
            }
            var claimsMod = ztone.getClaims();
            var pvpBypass = claimsMod != null ? claimsMod.getPvPClaimBypass() : null;
            if (pvpBypass != null && (pvpBypass.isPlayerBypassed(player) || pvpBypass.isClaimBypassed(claim.id()))) {
                return false;
            }
            return true;
        }
        return false;
    }

    private ClaimManager resolveClaimManager() {
        if (claimManager != null) return claimManager;
        Ztone ztone = Ztone.getInstance();
        return (ztone != null && ztone.getClaims() != null) ? ztone.getClaims().getClaimManager() : null;
    }

    private boolean teleportBypassingCombat(Player player, Location target) {
        Ztone ztone = Ztone.getInstance();
        if (ztone != null && ztone.getPvpManager() != null
                && ztone.getPvpManager().getBorderHoppingManager() != null) {
            return ztone.getPvpManager().getBorderHoppingManager().safeTeleport(player, target);
        }
        return player.teleport(target);
    }
}
