package de.Z7534.ztone.pvpmanager.listeners;

import de.Z7534.ztone.pvpmanager.Pvpmanager;
import de.Z7534.ztone.pvpmanager.hooks.WorldGuardHook;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Egg;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.event.entity.FoodLevelChangeEvent;

public class CombatListener implements Listener {

    private final Pvpmanager plugin;
    private final Map<UUID, Long> recentBlockedPvpTime = new ConcurrentHashMap<>();

    private void markPvpBlocked(Player attacker, Player victim) {
        long now = System.currentTimeMillis();
        if (attacker != null) {
            recentBlockedPvpTime.put(attacker.getUniqueId(), now);
        }
        if (victim != null) {
            recentBlockedPvpTime.put(victim.getUniqueId(), now);
        }
    }

    public boolean isRecentlyPvpBlocked(UUID playerId) {
        Long time = recentBlockedPvpTime.get(playerId);
        return time != null && (System.currentTimeMillis() - time) < 300L;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (isRecentlyPvpBlocked(player.getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamageLowest(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }

        Player attacker = resolveAttacker(event);
        if (attacker == null || attacker.equals(victim) || isNpc(attacker) || isNpc(victim)) {
            return;
        }

        if (plugin.getOverrideManager().isOverriding(attacker.getUniqueId())) {
            return;
        }

        if (isWorldExcluded(attacker, victim)) {
            event.setCancelled(true);
            event.setDamage(0);
            markPvpBlocked(attacker, victim);
            return;
        }

        if (isWorldGuardDenied(attacker, victim)) {
            event.setCancelled(true);
            event.setDamage(0);
            markPvpBlocked(attacker, victim);
            return;
        }

        if (!isPvpAllowedAtLocations(attacker, victim)) {
            event.setCancelled(true);
            event.setDamage(0);
            markPvpBlocked(attacker, victim);
            return;
        }

        if (plugin.getRespawnProtectionManager().isProtected(victim.getUniqueId())
                || plugin.getRespawnProtectionManager().isProtected(attacker.getUniqueId())) {
            event.setCancelled(true);
            event.setDamage(0);
            markPvpBlocked(attacker, victim);
            return;
        }

        boolean atWar = warForcesPvP(attacker, victim);
        boolean attackerCanPvP = atWar || plugin.canPvP(attacker);
        boolean victimCanPvP = atWar || plugin.canPvP(victim);

        if (!victimCanPvP || !attackerCanPvP) {
            event.setCancelled(true);
            event.setDamage(0);
            markPvpBlocked(attacker, victim);
        }
    }

    public CombatListener(Pvpmanager plugin) {
        this.plugin = plugin;
    }

    public boolean isPvpAllowedAtLocations(Player attacker, Player victim) {
        if (attacker == null || victim == null) return false;
        if (plugin.getOverrideManager().isOverriding(attacker.getUniqueId())) return true;
        if (plugin.getHookManager() != null && plugin.getHookManager().worldGuard() != null
                && plugin.getHookManager().worldGuard().isForcePvpAllowed(attacker.getLocation())
                && plugin.getHookManager().worldGuard().isForcePvpAllowed(victim.getLocation())) {
            return true;
        }

        if (plugin.getPlugin().getConfigManager().isClaimsEnabled() && plugin.getPlugin().getClaims() != null) {
            var claimsPlugin = plugin.getPlugin().getClaims();
            var claimManager = claimsPlugin.getClaimManager();
            var victimClaim = claimManager.getClaimAt(victim.getLocation());
            var attackerClaim = claimManager.getClaimAt(attacker.getLocation());

            var pvpClaimBypass = claimsPlugin.getPvPClaimBypass();
            boolean playerBypassed = pvpClaimBypass != null && (
                    pvpClaimBypass.isPlayerBypassed(attacker) || pvpClaimBypass.isPlayerBypassed(victim));
            boolean staffBypass = claimsPlugin.getBypassManager() != null && claimsPlugin.getBypassManager().isActive(attacker);

            if (playerBypassed || staffBypass) {
                return true;
            }

            boolean victimInProtectedClaim = victimClaim != null && (pvpClaimBypass == null || !pvpClaimBypass.isClaimBypassed(victimClaim.id()));
            boolean attackerInProtectedClaim = attackerClaim != null && (pvpClaimBypass == null || !pvpClaimBypass.isClaimBypassed(attackerClaim.id()));

            if (victimInProtectedClaim || attackerInProtectedClaim) {
                return false;
            }

            return true;
        }

        return true;
    }

    private boolean warForcesPvP(Player attacker, Player victim) {
        if (!plugin.getPlugin().areWarOpponentsWithPvP(attacker.getUniqueId(), victim.getUniqueId())) return false;
        return !plugin.getPlugin().isInAnyClaim(attacker.getLocation())
                && !plugin.getPlugin().isInAnyClaim(victim.getLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHitExplosive(EntityDamageByEntityEvent event) {
        Player hitter = resolveDirectOrShooter(event.getDamager());
        if (hitter == null) {
            return;
        }
        if (event.getEntity() instanceof TNTPrimed tnt) {
            tnt.setMetadata("ztone_tnt_hitter", new FixedMetadataValue(plugin.getPlugin(), hitter.getUniqueId()));
        } else if (event.getEntity() instanceof ExplosiveMinecart em) {
            em.setMetadata("ztone_tnt_hitter", new FixedMetadataValue(plugin.getPlugin(), hitter.getUniqueId()));
        } else if (event.getEntity() instanceof EnderCrystal crystal) {
            crystal.setMetadata("ztone_crystal_hitter", new FixedMetadataValue(plugin.getPlugin(), hitter.getUniqueId()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }

        Player attacker = resolveAttacker(event);

        if (isNpc(victim) || (attacker != null && isNpc(attacker))) {
            return;
        }

        if (attacker != null && !attacker.equals(victim) && plugin.getOverrideManager().isOverriding(attacker.getUniqueId())) {
            event.setCancelled(false);
            if (!isNoDamageHit(event) && canBeCombatTagged(attacker) && canBeCombatTagged(victim)) {
                applyTagAndMessages(attacker, victim);
            }
            return;
        }

        if (event.isCancelled()) {
            markPvpBlocked(attacker, victim);
            return;
        }

        if (event.getDamager() instanceof TNTPrimed || event.getDamager() instanceof ExplosiveMinecart) {
            Player sourceOrHitter = resolveAttacker(event);
            if (sourceOrHitter != null && sourceOrHitter.equals(victim)) {
                return;
            }
            if (!plugin.canPvP(victim) || (sourceOrHitter != null && !isPvpAllowedAtLocations(sourceOrHitter, victim))) {
                event.setCancelled(true);
                return;
            }
        }

        if (event.getDamager() instanceof EnderCrystal) {
            Player sourceOrHitter = resolveAttacker(event);
            if (sourceOrHitter != null && sourceOrHitter.equals(victim)) {
                return;
            }
            if (!plugin.canPvP(victim) || (sourceOrHitter != null && !isPvpAllowedAtLocations(sourceOrHitter, victim))) {
                event.setCancelled(true);
                return;
            }
        }

        if (attacker == null || attacker.equals(victim)) {
            return;
        }

        if (isWorldExcluded(attacker, victim)) {
            event.setCancelled(true);
            plugin.getMessageDispatcher().send(attacker, "World_Protection");
            return;
        }

        if (isWorldGuardDenied(attacker, victim)) {
            event.setCancelled(true);
            return;
        }

        if (!isPvpAllowedAtLocations(attacker, victim)) {
            event.setCancelled(true);
            markPvpBlocked(attacker, victim);
            return;
        }

        if (isFriendlyFireBlocked(attacker, victim)) {
            event.setCancelled(true);
            markPvpBlocked(attacker, victim);
            return;
        }

        if (plugin.getRespawnProtectionManager().isProtected(victim.getUniqueId())) {
            event.setCancelled(true);
            long left = plugin.getRespawnProtectionManager().remainingSeconds(victim.getUniqueId());
            plugin.getMessageDispatcher().send(attacker, "Respawn_Protection_Attacker",
                    Map.of("player", victim.getName(), "time", String.valueOf(left)));
            plugin.getMessageDispatcher().send(victim, "Respawn_Protection_Victim",
                    Map.of("time", String.valueOf(left)));
            return;
        }

        if (plugin.getRespawnProtectionManager().isProtected(attacker.getUniqueId())) {
            event.setCancelled(true);
            long left = plugin.getRespawnProtectionManager().remainingSeconds(attacker.getUniqueId());
            plugin.getMessageDispatcher().send(attacker, "Respawn_Protection_Cannot_Attack",
                    Map.of("time", String.valueOf(left)));
            return;
        }

        boolean atWar = warForcesPvP(attacker, victim);
        boolean attackerCanPvP = atWar || plugin.canPvP(attacker);
        boolean victimCanPvP = atWar || plugin.canPvP(victim);

        if (!victimCanPvP) {
            event.setCancelled(true);
            markPvpBlocked(attacker, victim);
            plugin.getMessageDispatcher().send(victim, "Attack_Denied_You");
            plugin.getMessageDispatcher().send(attacker, "Attack_Denied_Other", Map.of("player", victim.getName()));
            return;
        }
        if (!attackerCanPvP) {
            event.setCancelled(true);
            markPvpBlocked(attacker, victim);
            plugin.getMessageDispatcher().send(attacker, "Attack_Denied_You");
            return;
        }

        if (isNoDamageHit(event)) {
            return;
        }

        if (canBeCombatTagged(attacker) && canBeCombatTagged(victim)) {
            applyTagAndMessages(attacker, victim);
        }

        if (plugin.getConfigManager().config().getBoolean("Other Settings.PvP Blood", true)) {
            victim.getWorld().spawnParticle(Particle.BLOCK, victim.getLocation().add(0, 1, 0),
                    10, 0.3, 0.5, 0.3, Material.REDSTONE_BLOCK.createBlockData());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPetDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Tameable tameable)) {
            return;
        }
        if (!tameable.isTamed() || tameable.getOwner() == null) {
            return;
        }
        UUID ownerUuid = tameable.getOwner().getUniqueId();
        Player attacker = resolveAttacker(event);
        if (attacker == null || attacker.getUniqueId().equals(ownerUuid)) {
            return;
        }

        boolean ownerPvP = plugin.canPvP(ownerUuid);
        boolean attackerPvP = plugin.canPvP(attacker);

        if (!ownerPvP || !attackerPvP) {
            event.setCancelled(true);
            plugin.getMessageDispatcher().send(attacker, !ownerPvP ? "Pet_Protected_Owner" : "Pet_Protected_Attacker");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getCaught() instanceof Player victim && !victim.equals(event.getPlayer())) {
            Player fisher = event.getPlayer();
            if (isNpc(fisher) || isNpc(victim)) {
                return;
            }
            if (!canEngagePvp(fisher, victim)) {
                event.setCancelled(true);
                event.getHook().remove();
                plugin.getMessageDispatcher().send(fisher, "Attack_Denied_Other", Map.of("player", victim.getName()));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotionSplash(PotionSplashEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player attacker)) {
            return;
        }
        if (isNpc(attacker)) {
            return;
        }
        boolean hasHarmful = false;
        for (PotionEffect effect : event.getPotion().getEffects()) {
            if (isHarmfulPotion(effect.getType())) {
                hasHarmful = true;
                break;
            }
        }
        if (!hasHarmful) {
            return;
        }

        for (LivingEntity entity : event.getAffectedEntities()) {
            if (entity instanceof Player victim && !victim.equals(attacker) && !isNpc(victim)) {
                if (event.getIntensity(victim) <= 0.0) {
                    continue;
                }
                if (!canEngagePvp(attacker, victim)) {
                    event.setIntensity(victim, 0.0);
                } else if (canBeCombatTagged(attacker) && canBeCombatTagged(victim)) {
                    applyTagAndMessages(attacker, victim);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAreaCloud(AreaEffectCloudApplyEvent event) {
        if (!(event.getEntity().getSource() instanceof Player attacker)) {
            return;
        }
        if (isNpc(attacker)) {
            return;
        }
        boolean hasHarmful = false;
        for (PotionEffect effect : event.getEntity().getCustomEffects()) {
            if (isHarmfulPotion(effect.getType())) {
                hasHarmful = true;
                break;
            }
        }
        if (event.getEntity().getBasePotionType() != null) {
            for (PotionEffect effect : event.getEntity().getBasePotionType().getPotionEffects()) {
                if (isHarmfulPotion(effect.getType())) {
                    hasHarmful = true;
                    break;
                }
            }
        }
        if (!hasHarmful) {
            return;
        }

        for (LivingEntity entity : new ArrayList<>(event.getAffectedEntities())) {
            if (entity instanceof Player victim && !victim.equals(attacker) && !isNpc(victim)) {
                if (!canEngagePvp(attacker, victim)) {
                    event.getAffectedEntities().remove(victim);
                } else if (canBeCombatTagged(attacker) && canBeCombatTagged(victim)) {
                    applyTagAndMessages(attacker, victim);
                }
            }
        }
    }

    private boolean isNpc(Player player) {
        return player == null || player.hasMetadata("NPC");
    }

    private boolean canBeCombatTagged(Player player) {
        if (player == null || player.hasMetadata("NPC") || player.isDead()) {
            return false;
        }
        GameMode gm = player.getGameMode();
        return gm != GameMode.CREATIVE && gm != GameMode.SPECTATOR;
    }

    private boolean isNoDamageHit(EntityDamageByEntityEvent event) {
        if (!plugin.getConfigManager().config().getBoolean("Other Settings.Ignore No Damage Hits", true)) {
            return false;
        }
        if (event.getDamage() <= 0.0) {
            return true;
        }
        Entity damager = event.getDamager();
        return damager instanceof Snowball || damager instanceof Egg || damager instanceof FishHook;
    }

    private boolean isWorldExcluded(Player attacker, Player victim) {
        var exclusions = plugin.getConfigManager().config().getStringList("General Settings.World Exclusions");
        return exclusions.contains(victim.getWorld().getName())
                || exclusions.contains(attacker.getWorld().getName());
    }

    private boolean isWorldGuardDenied(Player attacker, Player victim) {
        if (plugin.getHookManager() == null || plugin.getHookManager().worldGuard() == null) {
            return false;
        }
        return plugin.getHookManager().worldGuard().queryPvpState(victim.getLocation()) == WorldGuardHook.PvpState.DENY
                || plugin.getHookManager().worldGuard().queryPvpState(attacker.getLocation()) == WorldGuardHook.PvpState.DENY;
    }

    private boolean isFriendlyFireBlocked(Player attacker, Player victim) {
        var ztone = plugin.getPlugin();
        if (ztone == null || ztone.getConfigManager() == null || !ztone.getConfigManager().isClansystemEnabled()) {
            return false;
        }
        if (ztone.getConfigManager().isDisableFriendlyFire()
                && ztone.isSameClan(attacker.getUniqueId(), victim.getUniqueId())) {
            return true;
        }
        return ztone.getConfigManager().isDisableAllyFire()
                && ztone.isAlly(attacker.getUniqueId(), victim.getUniqueId());
    }

    private boolean canEngagePvp(Player attacker, Player victim) {
        if (plugin.getOverrideManager().isOverriding(attacker.getUniqueId())) {
            return true;
        }
        if (isWorldExcluded(attacker, victim) || isWorldGuardDenied(attacker, victim)) {
            return false;
        }
        if (!isPvpAllowedAtLocations(attacker, victim)) {
            return false;
        }
        if (plugin.getRespawnProtectionManager().isProtected(victim.getUniqueId())
                || plugin.getRespawnProtectionManager().isProtected(attacker.getUniqueId())) {
            return false;
        }
        if (isFriendlyFireBlocked(attacker, victim)) {
            return false;
        }
        boolean atWar = warForcesPvP(attacker, victim);
        return atWar || (plugin.canPvP(victim) && plugin.canPvP(attacker));
    }

    private boolean isHarmfulPotion(PotionEffectType type) {
        if (type == null) return false;
        return type == PotionEffectType.INSTANT_DAMAGE
                || type == PotionEffectType.POISON
                || type == PotionEffectType.SLOWNESS
                || type == PotionEffectType.WEAKNESS
                || type == PotionEffectType.WITHER
                || type == PotionEffectType.BLINDNESS
                || type == PotionEffectType.MINING_FATIGUE
                || type == PotionEffectType.LEVITATION
                || type == PotionEffectType.NAUSEA
                || type == PotionEffectType.DARKNESS
                || type == PotionEffectType.WIND_CHARGED
                || type == PotionEffectType.INFESTED
                || type == PotionEffectType.OOZING
                || type == PotionEffectType.WEAVING;
    }

    private void applyTagAndMessages(Player attacker, Player victim) {
        boolean attackerNewlyTagged = plugin.getCombatManager().tag(attacker, victim);
        boolean victimNewlyTagged = plugin.getCombatManager().tag(victim, attacker);

        if (attackerNewlyTagged) {
            plugin.getMessageDispatcher().send(attacker, "Tagged_Attacker", Map.of("player", victim.getName()));
        }
        if (victimNewlyTagged) {
            plugin.getMessageDispatcher().send(victim, "Tagged_Defender", Map.of("player", attacker.getName()));
        }
    }

    private Player resolveDirectOrShooter(Entity damager) {
        if (damager instanceof Player p) {
            return p;
        }
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            return p;
        }
        return null;
    }

    private Player resolveAttacker(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player player) {
            return player;
        }
        if (damager instanceof TNTPrimed tnt) {
            if (tnt.hasMetadata("ztone_tnt_hitter")) {
                UUID id = (UUID) tnt.getMetadata("ztone_tnt_hitter").get(0).value();
                Player p = Bukkit.getPlayer(id);
                if (p != null) return p;
            }
            if (tnt.getSource() instanceof Player player) {
                return player;
            }
        }
        if (damager instanceof ExplosiveMinecart em) {
            if (em.hasMetadata("ztone_tnt_hitter")) {
                UUID id = (UUID) em.getMetadata("ztone_tnt_hitter").get(0).value();
                Player p = Bukkit.getPlayer(id);
                if (p != null) return p;
            }
        }
        if (damager instanceof EnderCrystal crystal) {
            if (crystal.hasMetadata("ztone_crystal_hitter")) {
                UUID id = (UUID) crystal.getMetadata("ztone_crystal_hitter").get(0).value();
                Player p = Bukkit.getPlayer(id);
                if (p != null) return p;
            }
        }
        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Player player) {
            return player;
        }
        if (damager instanceof Firework fr && fr.getShooter() instanceof Player player) {
            return player;
        }
        if (damager instanceof org.bukkit.entity.LightningStrike lightning) {
            if (lightning.getCausingEntity() instanceof Player player) {
                return player;
            }
        }
        return null;
    }
}
