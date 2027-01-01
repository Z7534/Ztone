package de.Z7534.ztone.claims.manager;

import de.Z7534.ztone.claims.config.ConfigManager;
import de.Z7534.ztone.claims.database.ClaimRepository;
import de.Z7534.ztone.claims.database.PlayerRepository;
import de.Z7534.ztone.claims.hook.WorldGuardHook;
import de.Z7534.ztone.claims.model.Claim;
import de.Z7534.ztone.claims.model.ChunkPos;
import de.Z7534.ztone.claims.model.PlayerData;
import de.Z7534.ztone.claims.model.ClaimLogEntry;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ClaimManager {

    public static final String HIGHTEAM_OWNER_NAME = "HIGHTEAM";
    public static final UUID HIGHTEAM_OWNER_UUID = UUID.nameUUIDFromBytes(
            "StoneUniverse:Claims:HIGHTEAM".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    private static final Pattern START_PERM = Pattern.compile("^claims\\.start\\.(\\d+)$");

    public static boolean isHighTeamOwner(UUID uuid) {
        return HIGHTEAM_OWNER_UUID.equals(uuid);
    }

    public static boolean isHighTeamClaim(Claim claim) {
        return claim != null && isHighTeamOwner(claim.owner());
    }

    /**
     * HIGHTEAM-Claims duerfen ausschliesslich von OP-Spielern, Spielern mit Wildcard-Recht {@code *}
     * oder der Konsole (isOp() == true) verwaltet bzw. geunclaimt werden.
     */
    public static boolean canManageHighTeamClaim(org.bukkit.command.CommandSender sender) {
        return sender != null && (sender.isOp() || sender.hasPermission("*"));
    }

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final ClaimRepository claimRepository;
    private final PlayerRepository playerRepository;

    private final Map<Long, Claim> claimsById = new ConcurrentHashMap<>();
    private final Map<ChunkPos, Claim> chunkIndex = new ConcurrentHashMap<>();
    private final Map<UUID, PlayerData> playerData = new ConcurrentHashMap<>();
    private final BypassManager bypass;
    private WorldGuardHook worldGuardHook;

    public ClaimManager(JavaPlugin plugin, ConfigManager config,
                        ClaimRepository claimRepository, PlayerRepository playerRepository,
                        BypassManager bypass) {
        this.bypass = bypass;
        this.plugin = plugin;
        this.config = config;
        this.claimRepository = claimRepository;
        this.playerRepository = playerRepository;
    }

    public void loadAll() {
        claimsById.clear();
        chunkIndex.clear();
        for (Claim claim : claimRepository.loadAll()) {
            index(claim);
        }
        playerData.clear();
        playerData.putAll(playerRepository.loadAll());
        claimRepository.migrateExistingClaimsToLogs();
        claimRepository.migrateExistingAccessToLogs();
        int merged = mergeAllAdjacentClaims();
        if (merged > 0) {
            plugin.getLogger().info("Automatisch zusammengeführt: " + merged + " aneinandergrenzende Claims.");
        }
        plugin.getLogger().info("Geladen: " + claimsById.size() + " Claims, " + playerData.size() + " Spieler-Datensätze.");
    }

    private void index(Claim claim) {
        claimsById.put(claim.id(), claim);
        for (ChunkPos pos : claim.chunks()) {
            chunkIndex.put(pos, claim);
        }
    }

    private void unindex(Claim claim) {
        claimsById.remove(claim.id());
        for (ChunkPos pos : claim.chunks()) {
            chunkIndex.remove(pos, claim);
        }
    }

    public PlayerData getOrCreatePlayerData(UUID uuid, String name) {
        PlayerData pd = playerData.get(uuid);
        if (pd == null) {
            pd = new PlayerData(uuid, name);
            playerData.put(uuid, pd);
            savePlayerAsync(pd);
        } else if (!pd.name().equalsIgnoreCase(name)) {
            pd.setName(name);
        }
        return pd;
    }

    public Optional<PlayerData> findPlayerData(UUID uuid) {
        return Optional.ofNullable(playerData.get(uuid));
    }

    public Optional<PlayerData> findPlayerDataByNameBlocking(String name) {
        for (PlayerData pd : playerData.values()) {
            if (pd.name().equalsIgnoreCase(name)) {
                return Optional.of(pd);
            }
        }
        return playerRepository.findByName(name);
    }

    public void ensurePlayerData(UUID uuid, String name) {
        if (!playerData.containsKey(uuid)) {
            getOrCreatePlayerData(uuid, name);
        }
    }

    public String resolvePlayerName(UUID uuid) {
        if (uuid == null) return "Konsole";
        if (isHighTeamOwner(uuid)) return HIGHTEAM_OWNER_NAME;
        PlayerData pd = playerData.get(uuid);
        if (pd != null && pd.name() != null && !pd.name().isBlank()) {
            return pd.name();
        }
        var offline = org.bukkit.Bukkit.getOfflinePlayer(uuid);
        if (offline.getName() != null) {
            return offline.getName();
        }
        return uuid.toString();
    }

    private void async(Runnable task) {
        claimRepository.async(task);
    }

    public void savePlayerAsync(PlayerData pd) {
        final PlayerData snapshot = pd.copy();
        async(() -> playerRepository.upsert(snapshot));
    }

    public void savePlayerSync(PlayerData pd) {
        playerRepository.upsert(pd);
    }

    public int getMaxClaimSlots(Player player) {
        if (config.bypassIgnoresClaimLimit() && bypass.isActive(player)) {
            return Integer.MAX_VALUE;
        }
        int max = 0;
        for (org.bukkit.permissions.PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (!info.getValue()) continue;
            Matcher m = START_PERM.matcher(info.getPermission());
            if (m.matches()) {
                try {
                    max = Math.max(max, Integer.parseInt(m.group(1)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        PlayerData pd = getOrCreatePlayerData(player.getUniqueId(), player.getName());
        return max + pd.bonusClaimSlots();
    }

    public int getUsedClaimSlots(UUID owner) {
        int used = 0;
        for (Claim c : claimsById.values()) {
            if (c.owner().equals(owner)) {
                used += c.chunks().size();
            }
        }
        return used;
    }

    public int getFreeClaimSlots(Player player) {
        int max = getMaxClaimSlots(player);
        if (max == Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return max - getUsedClaimSlots(player.getUniqueId());
    }

    public enum PayResult {
        OK, INVALID_AMOUNT, SELF, NOT_ENOUGH_FREE, NOT_ENOUGH_OWN
    }

    public PayResult validatePay(Player sender, UUID target, int amount) {
        if (amount <= 0) {
            return PayResult.INVALID_AMOUNT;
        }
        if (sender.getUniqueId().equals(target)) {
            return PayResult.SELF;
        }
        int free = getFreeClaimSlots(sender);
        if (free < amount) {
            return PayResult.NOT_ENOUGH_FREE;
        }
        PlayerData senderData = getOrCreatePlayerData(sender.getUniqueId(), sender.getName());
        if (senderData.bonusClaimSlots() < amount) {
            return PayResult.NOT_ENOUGH_OWN;
        }
        return PayResult.OK;
    }

    public void executePay(Player sender, UUID targetUuid, String targetName, int amount) {
        PlayerData senderData = getOrCreatePlayerData(sender.getUniqueId(), sender.getName());
        senderData.setBonusClaimSlots(senderData.bonusClaimSlots() - amount);
        savePlayerAsync(senderData);

        ensurePlayerData(targetUuid, targetName);
        PlayerData targetData = findPlayerData(targetUuid).orElseThrow();
        long newBonus = Math.min(Integer.MAX_VALUE, (long) targetData.bonusClaimSlots() + amount);
        targetData.setBonusClaimSlots((int) newBonus);
        savePlayerAsync(targetData);
    }

    public enum TransferResult {
        OK, SELF, CLAIM_GONE, NOT_ENOUGH_SPACE
    }

    public TransferResult validateTransfer(Claim claim, Player newOwner) {
        Claim current = claimsById.get(claim.id());
        if (current == null) {
            return TransferResult.CLAIM_GONE;
        }
        if (current.owner().equals(newOwner.getUniqueId())) {
            return TransferResult.SELF;
        }
        int needed = current.chunks().size();
        int free = getFreeClaimSlots(newOwner);
        if (free < needed) {
            return TransferResult.NOT_ENOUGH_SPACE;
        }
        return TransferResult.OK;
    }

    public boolean transferClaim(Claim claim, UUID newOwner, String newOwnerName) {
        return transferClaim(claim, newOwner, newOwnerName, null, null);
    }

    public boolean transferClaim(Claim claim, UUID newOwner, String newOwnerName, UUID actorUuid, String actorName) {
        Claim current = claimsById.get(claim.id());
        if (current == null) {
            return false;
        }
        ensurePlayerData(newOwner, newOwnerName);
        UUID oldOwner = current.owner();
        String oldOwnerName = resolvePlayerName(oldOwner);
        current.setOwner(newOwner);
        current.trusted().remove(newOwner);
        current.banned().remove(newOwner);
        async(() -> {
            claimRepository.updateOwner(current.id(), newOwner);
            claimRepository.removeTrust(current.id(), newOwner);
            claimRepository.removeBan(current.id(), newOwner);
        });

        UUID actualActor = actorUuid != null ? actorUuid : oldOwner;
        String resolvedActorName = actorName != null ? actorName : resolvePlayerName(actualActor);
        String details = "Besitzer übertragen: " + oldOwnerName + " -> " + newOwnerName;
        claimRepository.logAsync(current.id(), current.name(), current.world(), actualActor, resolvedActorName, "TRANSFER", details, new HashSet<>(current.chunks()));

        mergeAdjacentClaimsFor(newOwner, current.world());
        return true;
    }

    /**
     * Uebertraegt einen inaktiven Claim nach Ablauf der Inaktivitaetsfrist an {@code HIGHTEAM}
     * statt ihn zu loeschen. Der Claim gehoert fortan keinem Spieler mehr, alle bisherigen
     * Spieler-Rechte (Trust, Manager, Bans, Clan-/Ally-Trust, Visitor-Rechte) werden entfernt
     * und benachbarte HIGHTEAM-Claims werden bewusst NICHT automatisch zusammengeführt.
     */
    public boolean transferClaimToHighTeam(Claim claim, long offlineDays, UUID actorUuid, String actorName) {
        String durationLabel = offlineDays + (offlineDays == 1L ? " Tag" : " Tagen");
        return transferClaimToHighTeam(claim, durationLabel, actorUuid, actorName);
    }

    public boolean transferClaimToHighTeam(Claim claim, String offlineDurationLabel, UUID actorUuid, String actorName) {
        if (claim == null) {
            return false;
        }
        Claim current = claimsById.get(claim.id());
        if (current == null || isHighTeamOwner(current.owner())) {
            return false;
        }
        UUID oldOwner = current.owner();
        String oldOwnerName = resolvePlayerName(oldOwner);

        current.setOwner(HIGHTEAM_OWNER_UUID);
        current.trusted().clear();
        current.managers().clear();
        current.banned().clear();
        current.setClanTrustEnabled(false);
        current.setClanPermissionMask(de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK);
        current.setAllyTrustEnabled(false);
        current.setAllyPermissionMask(de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK);
        current.setBanAll(false);
        current.setVisitorPermissionMask(de.Z7534.ztone.claims.model.ClaimPermission.NONE_MASK);

        final long claimId = current.id();
        async(() -> claimRepository.transferClaimToHighTeam(claimId, HIGHTEAM_OWNER_UUID));

        UUID actualActor = actorUuid != null ? actorUuid : oldOwner;
        String resolvedActorName = (actorName != null && !actorName.isBlank()) ? actorName : "AutoInactivityCleanup";
        String duration = (offlineDurationLabel != null && !offlineDurationLabel.isBlank()) ? offlineDurationLabel : "40 Tagen";
        String details = "Nach " + duration + " Inaktivität an " + HIGHTEAM_OWNER_NAME
                + " übertragen (ehem. Besitzer: " + oldOwnerName + ", " + current.chunks().size() + " Chunks)";
        claimRepository.logAsync(current.id(), current.name(), current.world(), actualActor, resolvedActorName,
                "INACTIVITY_TRANSFER", details, new HashSet<>(current.chunks()));
        return true;
    }

    public Claim getClaimAt(ChunkPos pos) {
        return chunkIndex.get(pos);
    }

    public Claim getClaimAt(Location loc) {
        if (loc.getWorld() == null) return null;
        return getClaimAt(new ChunkPos(loc.getWorld().getName(), loc.getBlockX() >> 4, loc.getBlockZ() >> 4));
    }

    public Claim getById(long id) {
        return claimsById.get(id);
    }

    public Claim getOwned(UUID player, long id) {
        Claim claim = claimsById.get(id);
        return (claim != null && (claim.owner().equals(player) || claim.isManager(player))) ? claim : null;
    }

    public List<Claim> claimsManagedBy(UUID player) {
        List<Claim> list = new ArrayList<>();
        for (Claim c : claimsById.values()) {
            if (c.isManager(player)) {
                list.add(c);
            }
        }
        return list;
    }

    public Set<Claim> getClaimsWithinRadius(Location loc, int radius) {
        Set<Claim> result = new HashSet<>();
        if (loc.getWorld() == null || radius < 0) return result;
        String world = loc.getWorld().getName();
        int minChunkX = (loc.getBlockX() - radius) >> 4;
        int maxChunkX = (loc.getBlockX() + radius) >> 4;
        int minChunkZ = (loc.getBlockZ() - radius) >> 4;
        int maxChunkZ = (loc.getBlockZ() + radius) >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                Claim claim = chunkIndex.get(new ChunkPos(world, cx, cz));
                if (claim == null || result.contains(claim)) continue;
                if (chunkWithinRadius(cx, cz, loc, radius)) {
                    result.add(claim);
                }
            }
        }
        return result;
    }

    private boolean chunkWithinRadius(int chunkX, int chunkZ, Location loc, int radius) {
        double minX = chunkX << 4;
        double maxX = minX + 16;
        double minZ = chunkZ << 4;
        double maxZ = minZ + 16;
        double closestX = Math.max(minX, Math.min(loc.getX(), maxX));
        double closestZ = Math.max(minZ, Math.min(loc.getZ(), maxZ));
        double dx = closestX - loc.getX();
        double dz = closestZ - loc.getZ();
        return (dx * dx + dz * dz) <= (double) radius * radius;
    }

    public List<Claim> claimsOf(UUID owner) {
        List<Claim> result = new ArrayList<>();
        for (Claim c : claimsById.values()) {
            if (c.owner().equals(owner)) {
                result.add(c);
            }
        }
        result.sort(Comparator.comparingLong(Claim::id));
        return result;
    }

    public Collection<Claim> allClaims() {
        return claimsById.values();
    }

    public Set<String> getKnownPlayerNames() {
        Set<String> names = new HashSet<>();
        for (PlayerData pd : playerData.values()) {
            names.add(pd.name());
        }
        return names;
    }

    public Collection<PlayerData> getAllPlayerData() {
        return playerData.values();
    }

    public boolean isSpawnProtected(ChunkPos pos) {
        if (!config.spawnProtectionEnabled()) return false;
        if (config.spawnRadius() <= 0) return false;
        if (!pos.world().equalsIgnoreCase(config.spawnWorld())) return false;
        return isWithinRadius(pos, config.spawnX(), config.spawnZ(), config.spawnRadius());
    }

    public boolean isEndProtected(ChunkPos pos) {
        if (!config.endProtectionEnabled()) return false;
        if (config.endProtectionRadius() <= 0) return false;
        if (!pos.world().equalsIgnoreCase(config.endProtectionWorld())) return false;
        return isWithinRadius(pos, config.endProtectionX(), config.endProtectionZ(), config.endProtectionRadius());
    }

    private boolean isWithinRadius(ChunkPos pos, double centerX, double centerZ, double radius) {
        double chunkMinX = pos.x() << 4;
        double chunkMinZ = pos.z() << 4;
        double closestX = Math.max(chunkMinX, Math.min(centerX, chunkMinX + 16));
        double closestZ = Math.max(chunkMinZ, Math.min(centerZ, chunkMinZ + 16));
        double dx = closestX - centerX;
        double dz = closestZ - centerZ;
        return (dx * dx + dz * dz) <= (radius * radius);
    }

    public void setWorldGuardHook(WorldGuardHook worldGuardHook) {
        this.worldGuardHook = worldGuardHook;
    }

    public boolean isWorldGuardProtected(ChunkPos pos) {
        return worldGuardHook != null && worldGuardHook.isChunkInRegion(pos);
    }

    public boolean isDimensionEnabled(String world) {
        return config.dimensionEnabled(world);
    }

    public enum Result {
        OK, NOT_ENOUGH_SLOTS, SPAWN_PROTECTED, END_PROTECTED, DIMENSION_DISABLED, FOREIGN_CHUNK, NOTHING_SELECTED, WORLDGUARD_PROTECTED
    }

    public Result validate(Player player, Set<ChunkPos> toClaim, Set<ChunkPos> toUnclaim) {
        if (toClaim.isEmpty() && toUnclaim.isEmpty()) {
            return Result.NOTHING_SELECTED;
        }
        UUID uuid = player.getUniqueId();
        boolean bypassActive = bypass.isActive(player);

        int newChunks = 0;
        for (ChunkPos pos : toClaim) {
            Claim existing = getClaimAt(pos);
            if (existing != null && !existing.owner().equals(uuid)) {
                return Result.FOREIGN_CHUNK;
            }
            if (!bypassActive) {
                if (!isDimensionEnabled(pos.world())) return Result.DIMENSION_DISABLED;
                if (isSpawnProtected(pos)) return Result.SPAWN_PROTECTED;
                if (isEndProtected(pos)) return Result.END_PROTECTED;
                if (isWorldGuardProtected(pos)) return Result.WORLDGUARD_PROTECTED;
            }
            if (existing == null) {
                newChunks++;
            }
        }

        int released = 0;
        for (ChunkPos pos : toUnclaim) {
            Claim existing = getClaimAt(pos);
            if (existing != null && existing.owner().equals(uuid)) {
                released++;
            }
        }

        int used = getUsedClaimSlots(uuid);
        int after = used - released + newChunks;
        int max = getMaxClaimSlots(player);
        if (after > max && after > used) {
            return Result.NOT_ENOUGH_SLOTS;
        }
        return Result.OK;
    }

    public void apply(Player player, Set<ChunkPos> toClaim, Set<ChunkPos> toUnclaim) {
        UUID owner = player.getUniqueId();
        String ownerName = player.getName();
        if (!toUnclaim.isEmpty()) {
            unclaimChunks(owner, toUnclaim, owner, ownerName);
        }
        if (!toClaim.isEmpty()) {
            claimChunks(owner, ownerName, toClaim);
        }
    }

    private void claimChunks(UUID owner, String ownerName, Set<ChunkPos> newChunks) {
        Map<String, Set<ChunkPos>> byWorld = new HashMap<>();
        for (ChunkPos p : newChunks) {
            byWorld.computeIfAbsent(p.world(), w -> new HashSet<>()).add(p);
        }
        for (Map.Entry<String, Set<ChunkPos>> entry : byWorld.entrySet()) {
            claimChunksInWorld(owner, ownerName, entry.getKey(), entry.getValue());
        }
    }

    private void claimChunksInWorld(UUID owner, String ownerName, String world, Set<ChunkPos> newChunks) {
        Set<ChunkPos> ownerChunks = new HashSet<>();
        for (Claim c : claimsById.values()) {
            if (c.owner().equals(owner) && c.world().equals(world)) {
                ownerChunks.addAll(c.chunks());
            }
        }
        Set<ChunkPos> universe = new HashSet<>(ownerChunks);
        universe.addAll(newChunks);

        Set<ChunkPos> handled = new HashSet<>();
        for (ChunkPos start : newChunks) {
            if (handled.contains(start)) continue;
            Set<ChunkPos> component = floodFill(universe, start);
            handled.addAll(component);

            List<Claim> touched = new ArrayList<>();
            for (Claim c : claimsById.values()) {
                if (c.owner().equals(owner) && c.world().equals(world) && !Collections.disjoint(c.chunks(), component)) {
                    touched.add(c);
                }
            }

            if (touched.isEmpty()) {
                Claim claim = new Claim(-1, owner, generateClaimName(owner), world);
                claim.chunks().addAll(component);
                long id = claimRepositoryInsert(claim);
                if (id < 0) {
                    plugin.getLogger().severe("Claim konnte nicht in der Datenbank gespeichert werden, "
                            + component.size() + " Chunk(s) wurden NICHT geclaimt.");
                    continue;
                }
                claim.setId(id);
                index(claim);
                claimRepository.logAsync(id, claim.name(), world, owner, ownerName, "CLAIM",
                        "Neuer Claim erstellt (" + component.size() + " Chunks)", component);
            } else {
                touched.sort(Comparator.comparingInt(c -> -c.chunks().size()));
                Claim survivor = touched.get(0);
                Set<ChunkPos> newlyAdded = new HashSet<>(component);
                for (Claim c : touched) {
                    newlyAdded.removeAll(c.chunks());
                }

                unindex(survivor);
                survivor.chunks().clear();
                survivor.chunks().addAll(component);
                final long survivorId = survivor.id();
                for (int i = 1; i < touched.size(); i++) {
                    Claim victim = touched.get(i);
                    mergeAccessLists(survivor, victim);
                    if (victim.isBanAll() && !survivor.isBanAll()) {
                        survivor.setBanAll(true);
                        async(() -> claimRepository.setBanAll(survivorId, true));
                    }
                    if (victim.isClanTrustEnabled()) {
                        if (!survivor.isClanTrustEnabled()) {
                            survivor.setClanTrustEnabled(true);
                            survivor.setClanPermissionMask(victim.clanPermissionMask());
                            final int cMask = survivor.clanPermissionMask();
                            async(() -> {
                                claimRepository.setClanTrust(survivorId, true);
                                claimRepository.updateClanPermissionMask(survivorId, cMask);
                            });
                        } else {
                            int mergedMask = survivor.clanPermissionMask() | victim.clanPermissionMask();
                            if (mergedMask != survivor.clanPermissionMask()) {
                                survivor.setClanPermissionMask(mergedMask);
                                async(() -> claimRepository.updateClanPermissionMask(survivorId, mergedMask));
                            }
                        }
                    }
                    if (victim.isAllyTrustEnabled()) {
                        if (!survivor.isAllyTrustEnabled()) {
                            survivor.setAllyTrustEnabled(true);
                            survivor.setAllyPermissionMask(victim.allyPermissionMask());
                            final int aMask = survivor.allyPermissionMask();
                            async(() -> {
                                claimRepository.setAllyTrust(survivorId, true);
                                claimRepository.updateAllyPermissionMask(survivorId, aMask);
                            });
                        } else {
                            int mergedMask = survivor.allyPermissionMask() | victim.allyPermissionMask();
                            if (mergedMask != survivor.allyPermissionMask()) {
                                survivor.setAllyPermissionMask(mergedMask);
                                async(() -> claimRepository.updateAllyPermissionMask(survivorId, mergedMask));
                            }
                        }
                    }
                    for (UUID mgr : victim.managers()) {
                        if (survivor.managers().add(mgr)) {
                            async(() -> claimRepository.setManager(survivorId, mgr));
                        }
                    }
                    unindex(victim);
                    claimsById.remove(victim.id());
                    final long victimId = victim.id();
                    final Set<ChunkPos> victimChunks = new HashSet<>(victim.chunks());
                    final String victimName = victim.name();
                    async(() -> claimRepository.deleteClaim(victimId));
                    claimRepository.logAsync(survivorId, survivor.name(), world, owner, ownerName, "MERGE",
                            "Claim '" + victimName + "' (" + victimChunks.size() + " Chunks) mit '" + survivor.name() + "' zusammengeführt", victimChunks);
                }
                index(survivor);
                final Set<ChunkPos> survivorChunks = new HashSet<>(survivor.chunks());
                async(() -> claimRepository.replaceChunks(survivorId, survivorChunks));

                if (!newlyAdded.isEmpty()) {
                    claimRepository.logAsync(survivor.id(), survivor.name(), world, owner, ownerName, "CLAIM",
                            "Claim erweitert (+" + newlyAdded.size() + " Chunks)", newlyAdded);
                }
            }
        }
        mergeAdjacentClaimsFor(owner, world);
    }

    private void mergeAccessLists(Claim survivor, Claim victim) {
        UUID owner = survivor.owner();
        List<UUID> newBans = new ArrayList<>();
        Map<UUID, Integer> trustChanges = new HashMap<>();
        List<UUID> removedTrust = new ArrayList<>();

        for (UUID banned : victim.banned()) {
            if (banned.equals(owner)) continue;
            if (survivor.banned().add(banned)) {
                newBans.add(banned);
            }
            if (survivor.trusted().remove(banned) != null) {
                removedTrust.add(banned);
            }
        }

        for (Map.Entry<UUID, de.Z7534.ztone.claims.model.TrustedPlayer> entry : victim.trusted().entrySet()) {
            UUID uuid = entry.getKey();
            if (uuid.equals(owner) || survivor.banned().contains(uuid)) continue;
            int mask = entry.getValue().permissionMask();
            de.Z7534.ztone.claims.model.TrustedPlayer existing = survivor.trusted().get(uuid);
            if (existing == null) {
                survivor.trusted().put(uuid, new de.Z7534.ztone.claims.model.TrustedPlayer(uuid, mask));
                trustChanges.put(uuid, mask);
            } else {
                int merged = existing.permissionMask() | mask;
                if (merged != existing.permissionMask()) {
                    existing.setPermissionMask(merged);
                    trustChanges.put(uuid, merged);
                }
            }
        }

        final long survivorId = survivor.id();
        async(() -> {
            for (UUID uuid : removedTrust) claimRepository.removeTrust(survivorId, uuid);
            for (UUID uuid : newBans) claimRepository.setBan(survivorId, uuid);
            for (Map.Entry<UUID, Integer> e : trustChanges.entrySet()) {
                claimRepository.setTrust(survivorId, e.getKey(), e.getValue());
            }
        });
    }

    private long claimRepositoryInsert(Claim claim) {
        return claimRepository.insertClaim(claim);
    }

    private void unclaimChunks(UUID owner, Set<ChunkPos> toRemove) {
        unclaimChunks(owner, toRemove, null, null);
    }

    private void unclaimChunks(UUID owner, Set<ChunkPos> toRemove, UUID actorUuid, String actorName) {
        UUID actualActor = actorUuid != null ? actorUuid : owner;
        String resolvedActorName = actorName != null ? actorName : resolvePlayerName(actualActor);
        boolean isAdmin = actorUuid != null && !actorUuid.equals(owner);
        String action = isAdmin ? "ADMIN_UNCLAIM" : "UNCLAIM";

        Map<Long, Set<ChunkPos>> byClaim = new HashMap<>();
        for (ChunkPos pos : toRemove) {
            Claim claim = getClaimAt(pos);
            if (claim != null && claim.owner().equals(owner)) {
                byClaim.computeIfAbsent(claim.id(), id -> new HashSet<>()).add(pos);
            }
        }
        for (Map.Entry<Long, Set<ChunkPos>> entry : byClaim.entrySet()) {
            Claim claim = claimsById.get(entry.getKey());
            if (claim == null) continue;
            unindex(claim);
            Set<ChunkPos> removedChunks = entry.getValue();
            claim.chunks().removeAll(removedChunks);

            if (claim.chunks().isEmpty()) {
                claimsById.remove(claim.id());
                final long id = claim.id();
                async(() -> claimRepository.deleteClaim(id));
                String details = "Claim vollständig aufgelöst/ungeclaimt (" + removedChunks.size() + " Chunks"
                        + (isAdmin ? ", Besitzer: " + resolvePlayerName(owner) : "") + ")";
                claimRepository.logAsync(claim.id(), claim.name(), claim.world(), actualActor, resolvedActorName, action, details, removedChunks);
                continue;
            }

            String details = removedChunks.size() + " Chunk(s) ungeclaimt"
                    + (isAdmin ? " (Besitzer: " + resolvePlayerName(owner) + ")" : "");
            claimRepository.logAsync(claim.id(), claim.name(), claim.world(), actualActor, resolvedActorName, action, details, removedChunks);

            List<Set<ChunkPos>> components = splitIntoComponents(claim.chunks());
            components.sort((a, b) -> b.size() - a.size());

            claim.chunks().clear();
            claim.chunks().addAll(components.get(0));
            index(claim);
            final long keptId = claim.id();
            final Set<ChunkPos> keptChunks = new HashSet<>(claim.chunks());
            async(() -> claimRepository.replaceChunks(keptId, keptChunks));

            for (int i = 1; i < components.size(); i++) {
                Claim split = new Claim(-1, claim.owner(), generateClaimName(claim.owner()), claim.world());
                split.chunks().addAll(components.get(i));
                split.setVisitorPermissionMask(claim.visitorPermissionMask());
                split.setClanTrustEnabled(claim.isClanTrustEnabled());
                split.setClanPermissionMask(claim.clanPermissionMask());
                split.setAllyTrustEnabled(claim.isAllyTrustEnabled());
                split.setAllyPermissionMask(claim.allyPermissionMask());
                split.setBanAll(claim.isBanAll());
                claim.trusted().forEach((uuid, tp) -> split.trusted().put(uuid,
                        new de.Z7534.ztone.claims.model.TrustedPlayer(uuid, tp.permissionMask())));
                split.banned().addAll(claim.banned());
                split.managers().addAll(claim.managers());
                long id = claimRepository.insertClaim(split);
                if (id < 0) {
                    plugin.getLogger().severe("Abgetrennter Claim konnte nicht gespeichert werden, "
                            + components.get(i).size() + " Chunk(s) gehen verloren.");
                    continue;
                }
                split.setId(id);
                index(split);

                claimRepository.logAsync(split.id(), split.name(), split.world(), split.owner(),
                        resolvePlayerName(split.owner()), "CLAIM",
                        "Abgetrennter Teilclaim nach Unclaim (" + split.chunks().size() + " Chunks)", split.chunks());

                final long splitId = id;
                final Map<UUID, Integer> trustSnapshot = new HashMap<>();
                split.trusted().forEach((uuid, tp) -> trustSnapshot.put(uuid, tp.permissionMask()));
                final Set<UUID> banSnapshot = new HashSet<>(split.banned());
                final Set<UUID> managerSnapshot = new HashSet<>(split.managers());
                final int visitorMask = split.visitorPermissionMask();
                async(() -> {
                    for (Map.Entry<UUID, Integer> t : trustSnapshot.entrySet()) {
                        claimRepository.setTrust(splitId, t.getKey(), t.getValue());
                    }
                    for (UUID banned : banSnapshot) {
                        claimRepository.setBan(splitId, banned);
                    }
                    for (UUID mgr : managerSnapshot) {
                        claimRepository.setManager(splitId, mgr);
                    }
                    claimRepository.updateVisitorMask(splitId, visitorMask);
                });
            }
        }
    }

    private Set<ChunkPos> floodFill(Set<ChunkPos> universe, ChunkPos start) {
        Set<ChunkPos> component = new HashSet<>();
        Deque<ChunkPos> queue = new ArrayDeque<>();
        queue.add(start);
        component.add(start);
        while (!queue.isEmpty()) {
            ChunkPos cur = queue.poll();
            for (ChunkPos n : cur.neighbours()) {
                if (universe.contains(n) && !component.contains(n)) {
                    component.add(n);
                    queue.add(n);
                }
            }
        }
        return component;
    }

    private List<Set<ChunkPos>> splitIntoComponents(Set<ChunkPos> chunks) {
        List<Set<ChunkPos>> components = new ArrayList<>();
        Set<ChunkPos> remaining = new HashSet<>(chunks);
        while (!remaining.isEmpty()) {
            ChunkPos start = remaining.iterator().next();
            Set<ChunkPos> component = floodFill(remaining, start);
            components.add(component);
            remaining.removeAll(component);
        }
        return components;
    }

    private String generateClaimName(UUID owner) {
        Set<String> existing = new HashSet<>();
        for (Claim c : claimsById.values()) {
            if (c.owner().equals(owner)) existing.add(c.name());
        }
        int n = 1;
        String candidate;
        do {
            candidate = "Claim #" + n;
            n++;
        } while (existing.contains(candidate));
        return candidate;
    }

    public void renameClaim(Claim claim, String newName) {
        renameClaim(claim, newName, null, null);
    }

    public void renameClaim(Claim claim, String newName, UUID actorUuid, String actorName) {
        String oldName = claim.name();
        claim.setName(newName);
        final long claimId = claim.id();
        async(() -> claimRepository.updateName(claimId, newName));
        if (!Objects.equals(oldName, newName)) {
            logAccessChange(claim, actorUuid, actorName, "RENAME",
                    "Umbenannt: '" + oldName + "' -> '" + newName + "'");
        }
    }

    public void deleteClaim(Claim claim) {
        deleteClaim(claim, null, null);
    }

    public void deleteClaim(Claim claim, UUID actorUuid, String actorName) {
        unindex(claim);
        claimsById.remove(claim.id());
        final long claimId = claim.id();
        final Set<ChunkPos> chunksCopy = new HashSet<>(claim.chunks());
        async(() -> claimRepository.deleteClaim(claimId));

        UUID actualActor = actorUuid != null ? actorUuid : claim.owner();
        String resolvedActorName = actorName != null ? actorName : resolvePlayerName(actualActor);
        boolean isAdmin = actorUuid != null && !actorUuid.equals(claim.owner());
        String action = isAdmin ? "ADMIN_UNCLAIM" : "DELETE";
        String details = "Claim gelöscht (" + chunksCopy.size() + " Chunks"
                + (isAdmin ? ", ehem. Besitzer: " + resolvePlayerName(claim.owner()) : "") + ")";
        claimRepository.logAsync(claimId, claim.name(), claim.world(), actualActor, resolvedActorName, action, details, chunksCopy);
    }

    public ClaimRepository getClaimRepository() {
        return claimRepository;
    }

    /**
     * Stellt einen Claim samt Chunks, allen Trust-Rechten, Managern, Bans und Flags
     * direkt in DB & Speicher wieder her (ohne bereits belegte Chunks zu ueberschreiben).
     */
    public Claim restoreFullClaim(Claim restored) {
        if (restored == null || restored.chunks().isEmpty()) {
            return null;
        }
        // Sicherheit: Nur wirklich freie Chunks uebernehmen
        Set<ChunkPos> freeChunks = new LinkedHashSet<>();
        for (ChunkPos pos : restored.chunks()) {
            if (!chunkIndex.containsKey(pos)) {
                freeChunks.add(pos);
            }
        }
        if (freeChunks.isEmpty()) {
            return null;
        }
        restored.chunks().clear();
        restored.chunks().addAll(freeChunks);

        long newId = claimRepository.insertClaimFull(restored);
        if (newId < 0) {
            return null;
        }
        index(restored);
        return restored;
    }

    public boolean unclaimSingleChunk(ChunkPos pos) {
        return unclaimSingleChunk(pos, null, null);
    }

    public boolean unclaimSingleChunk(ChunkPos pos, UUID actorUuid, String actorName) {
        Claim claim = getClaimAt(pos);
        if (claim == null) {
            return false;
        }
        unclaimChunks(claim.owner(), Set.of(pos), actorUuid, actorName);
        return true;
    }

    private void logAccessChange(Claim claim, UUID actorUuid, String actorName, String action, String details) {
        UUID actualActor = actorUuid != null ? actorUuid : claim.owner();
        String resolvedActor = (actorName != null && !actorName.isBlank()) ? actorName : resolvePlayerName(actualActor);
        claimRepository.logAsync(claim.id(), claim.name(), claim.world(), actualActor, resolvedActor,
                action, details, Collections.emptySet());
    }

    public void setTrust(Claim claim, UUID player, int mask) {
        setTrust(claim, player, mask, null, null);
    }

    public void setTrust(Claim claim, UUID player, int mask, UUID actorUuid, String actorName) {
        de.Z7534.ztone.claims.model.TrustedPlayer tp = claim.trusted().get(player);
        boolean wasNew = (tp == null);
        int oldMask = tp != null ? tp.permissionMask() : 0;
        if (tp == null) {
            tp = new de.Z7534.ztone.claims.model.TrustedPlayer(player, mask);
            claim.trusted().put(player, tp);
        } else {
            tp.setPermissionMask(mask);
        }
        claim.banned().remove(player);
        final long claimId = claim.id();
        final int finalMask = mask;
        async(() -> {
            claimRepository.setTrust(claimId, player, finalMask);
            claimRepository.removeBan(claimId, player);
        });
        String targetName = resolvePlayerName(player);
        if (wasNew) {
            logAccessChange(claim, actorUuid, actorName, "TRUST_ADD",
                    "Spieler " + targetName + " getrustet — Rechte: "
                            + de.Z7534.ztone.claims.model.ClaimPermission.formatMask(mask));
        } else if (oldMask != mask) {
            logAccessChange(claim, actorUuid, actorName, "TRUST_PERMS",
                    "Rechte für " + targetName + " geändert: "
                            + de.Z7534.ztone.claims.model.ClaimPermission.formatDiff(oldMask, mask));
        }
    }

    public void removeTrust(Claim claim, UUID player) {
        removeTrust(claim, player, null, null);
    }

    public void removeTrust(Claim claim, UUID player, UUID actorUuid, String actorName) {
        boolean existed = claim.trusted().remove(player) != null;
        final long claimId = claim.id();
        async(() -> claimRepository.removeTrust(claimId, player));
        if (existed) {
            logAccessChange(claim, actorUuid, actorName, "TRUST_REMOVE",
                    "Spieler " + resolvePlayerName(player) + " Trust entzogen");
        }
    }

    public void setBan(Claim claim, UUID player) {
        setBan(claim, player, null, null);
    }

    public void setBan(Claim claim, UUID player, UUID actorUuid, String actorName) {
        if (claim.isOwner(player)) {
            return;
        }
        boolean wasTrusted = claim.trusted().remove(player) != null;
        boolean newlyBanned = claim.banned().add(player);
        final long claimId = claim.id();
        async(() -> {
            claimRepository.removeTrust(claimId, player);
            claimRepository.setBan(claimId, player);
        });
        if (newlyBanned) {
            logAccessChange(claim, actorUuid, actorName, "BAN_ADD",
                    "Spieler " + resolvePlayerName(player) + " vom Claim gebannt"
                            + (wasTrusted ? " (Trust entfernt)" : ""));
        }
    }

    public void removeBan(Claim claim, UUID player) {
        removeBan(claim, player, null, null);
    }

    public void removeBan(Claim claim, UUID player, UUID actorUuid, String actorName) {
        boolean existed = claim.banned().remove(player);
        final long claimId = claim.id();
        async(() -> claimRepository.removeBan(claimId, player));
        if (existed) {
            logAccessChange(claim, actorUuid, actorName, "BAN_REMOVE",
                    "Spieler " + resolvePlayerName(player) + " vom Claim entbannt");
        }
    }

    public void setVisitorMask(Claim claim, int mask) {
        setVisitorMask(claim, mask, null, null);
    }

    public void setVisitorMask(Claim claim, int mask, UUID actorUuid, String actorName) {
        int oldMask = claim.visitorPermissionMask();
        claim.setVisitorPermissionMask(mask);
        final long claimId = claim.id();
        async(() -> claimRepository.updateVisitorMask(claimId, mask));
        if (oldMask != mask) {
            logAccessChange(claim, actorUuid, actorName, "VISITOR_PERMS",
                    "Besucher-Rechte geändert: "
                            + de.Z7534.ztone.claims.model.ClaimPermission.formatDiff(oldMask, mask));
        }
    }

    public void setClanTrust(Claim claim, boolean enabled) {
        setClanTrust(claim, enabled, null, null);
    }

    public void setClanTrust(Claim claim, boolean enabled, UUID actorUuid, String actorName) {
        boolean old = claim.isClanTrustEnabled();
        claim.setClanTrustEnabled(enabled);
        final long claimId = claim.id();
        async(() -> claimRepository.setClanTrust(claimId, enabled));
        if (old != enabled) {
            String details = enabled
                    ? "Clan-Trust aktiviert — Rechte: " + de.Z7534.ztone.claims.model.ClaimPermission.formatMask(claim.clanPermissionMask())
                    : "Clan-Trust deaktiviert";
            logAccessChange(claim, actorUuid, actorName, "CLAN_TRUST", details);
        }
    }

    public void setClanPermissionMask(Claim claim, int mask) {
        setClanPermissionMask(claim, mask, null, null);
    }

    public void setClanPermissionMask(Claim claim, int mask, UUID actorUuid, String actorName) {
        int oldMask = claim.clanPermissionMask();
        claim.setClanPermissionMask(mask);
        final int clamped = claim.clanPermissionMask();
        final long claimId = claim.id();
        async(() -> claimRepository.updateClanPermissionMask(claimId, clamped));
        if (oldMask != clamped) {
            logAccessChange(claim, actorUuid, actorName, "CLAN_TRUST",
                    "Clan-Trust Rechte geändert: "
                            + de.Z7534.ztone.claims.model.ClaimPermission.formatDiff(oldMask, clamped));
        }
    }

    public void setAllyTrust(Claim claim, boolean enabled) {
        setAllyTrust(claim, enabled, null, null);
    }

    public void setAllyTrust(Claim claim, boolean enabled, UUID actorUuid, String actorName) {
        boolean old = claim.isAllyTrustEnabled();
        claim.setAllyTrustEnabled(enabled);
        final long claimId = claim.id();
        async(() -> claimRepository.setAllyTrust(claimId, enabled));
        if (old != enabled) {
            String details = enabled
                    ? "Allianz-Trust aktiviert — Rechte: " + de.Z7534.ztone.claims.model.ClaimPermission.formatMask(claim.allyPermissionMask())
                    : "Allianz-Trust deaktiviert";
            logAccessChange(claim, actorUuid, actorName, "ALLY_TRUST", details);
        }
    }

    public void setAllyPermissionMask(Claim claim, int mask) {
        setAllyPermissionMask(claim, mask, null, null);
    }

    public void setAllyPermissionMask(Claim claim, int mask, UUID actorUuid, String actorName) {
        int oldMask = claim.allyPermissionMask();
        claim.setAllyPermissionMask(mask);
        final int clamped = claim.allyPermissionMask();
        final long claimId = claim.id();
        async(() -> claimRepository.updateAllyPermissionMask(claimId, clamped));
        if (oldMask != clamped) {
            logAccessChange(claim, actorUuid, actorName, "ALLY_TRUST",
                    "Allianz-Trust Rechte geändert: "
                            + de.Z7534.ztone.claims.model.ClaimPermission.formatDiff(oldMask, clamped));
        }
    }

    public void setBanAll(Claim claim, boolean enabled) {
        setBanAll(claim, enabled, null, null);
    }

    public void setBanAll(Claim claim, boolean enabled, UUID actorUuid, String actorName) {
        boolean old = claim.isBanAll();
        claim.setBanAll(enabled);
        final long claimId = claim.id();
        async(() -> claimRepository.setBanAll(claimId, enabled));
        if (old != enabled) {
            String details = enabled
                    ? "Alle Fremden gebannt (Ban-All aktiviert)"
                    : "Alle-Fremden-Bann (Ban-All) aufgehoben";
            logAccessChange(claim, actorUuid, actorName, "BAN_ALL", details);
        }
    }

    public boolean toggleManager(Claim claim, UUID player) {
        return toggleManager(claim, player, null, null);
    }

    public boolean toggleManager(Claim claim, UUID player, UUID actorUuid, String actorName) {
        boolean nowManager;
        final long claimId = claim.id();
        if (claim.isManager(player)) {
            claim.managers().remove(player);
            async(() -> claimRepository.removeManager(claimId, player));
            nowManager = false;
            logAccessChange(claim, actorUuid, actorName, "MANAGER_REMOVE",
                    "Truster-Status (Co-Owner) von " + resolvePlayerName(player) + " entfernt");
        } else {
            claim.managers().add(player);
            async(() -> claimRepository.setManager(claimId, player));
            nowManager = true;
            logAccessChange(claim, actorUuid, actorName, "MANAGER_ADD",
                    "Spieler " + resolvePlayerName(player) + " zum Truster (Co-Owner) befördert");
        }
        return nowManager;
    }

    public int mergeAllAdjacentClaims() {
        Map<String, Set<UUID>> ownersByWorld = new HashMap<>();
        for (Claim c : claimsById.values()) {
            if (!isHighTeamOwner(c.owner())) {
                ownersByWorld.computeIfAbsent(c.world(), w -> new HashSet<>()).add(c.owner());
            }
        }

        int totalMerged = 0;
        for (Map.Entry<String, Set<UUID>> entry : ownersByWorld.entrySet()) {
            String world = entry.getKey();
            for (UUID owner : entry.getValue()) {
                totalMerged += mergeAdjacentClaimsFor(owner, world);
            }
        }
        return totalMerged;
    }

    public int mergeAdjacentClaimsFor(UUID owner, String world) {
        if (isHighTeamOwner(owner)) {
            return 0;
        }
        List<Claim> list = new ArrayList<>();
        for (Claim c : claimsById.values()) {
            if (c.owner().equals(owner) && c.world().equals(world)) {
                list.add(c);
            }
        }
        if (list.size() <= 1) {
            return 0;
        }

        Map<Long, Set<Long>> adj = new HashMap<>();
        for (Claim c : list) {
            adj.put(c.id(), new HashSet<>());
        }

        for (Claim c : list) {
            for (ChunkPos pos : c.chunks()) {
                for (ChunkPos n : pos.neighbours()) {
                    Claim other = chunkIndex.get(n);
                    if (other != null && other != c && other.owner().equals(owner) && other.world().equals(world)) {
                        adj.get(c.id()).add(other.id());
                        adj.get(other.id()).add(c.id());
                    }
                }
            }
        }

        Set<Long> visited = new HashSet<>();
        int mergedCount = 0;

        for (Claim c : list) {
            if (visited.contains(c.id())) continue;

            List<Claim> component = new ArrayList<>();
            Deque<Long> queue = new ArrayDeque<>();
            queue.add(c.id());
            visited.add(c.id());

            while (!queue.isEmpty()) {
                long curId = queue.poll();
                Claim curClaim = claimsById.get(curId);
                if (curClaim != null) {
                    component.add(curClaim);
                }
                for (long neighborId : adj.getOrDefault(curId, Collections.emptySet())) {
                    if (visited.add(neighborId)) {
                        queue.add(neighborId);
                    }
                }
            }

            if (component.size() > 1) {
                mergeClaimGroup(component);
                mergedCount += (component.size() - 1);
            }
        }

        return mergedCount;
    }

    private void mergeClaimGroup(List<Claim> component) {
        if (component == null || component.size() <= 1) return;

        component.sort(Comparator.comparingInt((Claim c) -> -c.chunks().size()).thenComparingLong(Claim::id));

        Claim survivor = component.get(0);
        Set<ChunkPos> allChunks = new HashSet<>();
        for (Claim c : component) {
            allChunks.addAll(c.chunks());
        }

        unindex(survivor);
        survivor.chunks().clear();
        survivor.chunks().addAll(allChunks);
        final long survivorId = survivor.id();

        for (int i = 1; i < component.size(); i++) {
            Claim victim = component.get(i);
            mergeAccessLists(survivor, victim);
            if (victim.isBanAll() && !survivor.isBanAll()) {
                survivor.setBanAll(true);
                async(() -> claimRepository.setBanAll(survivorId, true));
            }
            if (victim.isClanTrustEnabled()) {
                if (!survivor.isClanTrustEnabled()) {
                    survivor.setClanTrustEnabled(true);
                    survivor.setClanPermissionMask(victim.clanPermissionMask());
                    final int cMask = survivor.clanPermissionMask();
                    async(() -> {
                        claimRepository.setClanTrust(survivorId, true);
                        claimRepository.updateClanPermissionMask(survivorId, cMask);
                    });
                } else {
                    int mergedMask = survivor.clanPermissionMask() | victim.clanPermissionMask();
                    if (mergedMask != survivor.clanPermissionMask()) {
                        survivor.setClanPermissionMask(mergedMask);
                        async(() -> claimRepository.updateClanPermissionMask(survivorId, mergedMask));
                    }
                }
            }
            if (victim.isAllyTrustEnabled()) {
                if (!survivor.isAllyTrustEnabled()) {
                    survivor.setAllyTrustEnabled(true);
                    survivor.setAllyPermissionMask(victim.allyPermissionMask());
                    final int aMask = survivor.allyPermissionMask();
                    async(() -> {
                        claimRepository.setAllyTrust(survivorId, true);
                        claimRepository.updateAllyPermissionMask(survivorId, aMask);
                    });
                } else {
                    int mergedMask = survivor.allyPermissionMask() | victim.allyPermissionMask();
                    if (mergedMask != survivor.allyPermissionMask()) {
                        survivor.setAllyPermissionMask(mergedMask);
                        async(() -> claimRepository.updateAllyPermissionMask(survivorId, mergedMask));
                    }
                }
            }
            for (UUID mgr : victim.managers()) {
                if (survivor.managers().add(mgr)) {
                    async(() -> claimRepository.setManager(survivorId, mgr));
                }
            }
            unindex(victim);
            claimsById.remove(victim.id());
            final long victimId = victim.id();
            final Set<ChunkPos> victimChunks = new HashSet<>(victim.chunks());
            final String victimName = victim.name();
            async(() -> claimRepository.deleteClaim(victimId));
            claimRepository.logAsync(survivorId, survivor.name(), survivor.world(), survivor.owner(),
                    resolvePlayerName(survivor.owner()), "MERGE",
                    "Claim '" + victimName + "' (" + victimChunks.size() + " Chunks) mit '" + survivor.name() + "' zusammengeführt", victimChunks);
        }

        index(survivor);
        final Set<ChunkPos> survivorChunks = new HashSet<>(survivor.chunks());
        async(() -> claimRepository.replaceChunks(survivorId, survivorChunks));
    }

    public List<ClaimLogEntry> getLogsForLocation(String world, int chunkX, int chunkZ, Long claimId, int limit) {
        return claimRepository.getLogsForLocation(world, chunkX, chunkZ, claimId, limit);
    }

    public List<ClaimLogEntry> getLogsForClaim(long claimId, int limit) {
        return claimRepository.getLogsForClaim(claimId, limit);
    }

    public List<ClaimLogEntry> getLogsForClaim(long claimId, Collection<String> actions, int limit) {
        return claimRepository.getLogsForClaim(claimId, actions, limit);
    }
}
