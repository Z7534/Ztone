package de.Z7534.ztone;

import de.Z7534.ztone.claims.manager.ClaimMapRenderer;
import de.Z7534.ztone.util.GitHubUpdateChecker;
import de.Z7534.ztone.util.SmallCapsUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoreLogicTest {

    @Test
    void claimMapCursorDirectionMatchesMinecraftYaw() {
        assertEquals((byte) 0, ClaimMapRenderer.yawToCursorDirection(0f));     // South
        assertEquals((byte) 4, ClaimMapRenderer.yawToCursorDirection(90f));    // West
        assertEquals((byte) 8, ClaimMapRenderer.yawToCursorDirection(180f));   // North
        assertEquals((byte) 8, ClaimMapRenderer.yawToCursorDirection(-180f));  // North
        assertEquals((byte) 12, ClaimMapRenderer.yawToCursorDirection(270f));  // East
        assertEquals((byte) 12, ClaimMapRenderer.yawToCursorDirection(-90f));  // East
    }

    @Test
    void claimMapSubChunkCoordStaysInsideCenterChunk() {
        assertEquals((byte) -7, ClaimMapRenderer.subChunkToCursorCoord(0.0));
        assertEquals((byte) 0, ClaimMapRenderer.subChunkToCursorCoord(8.0));
        assertEquals((byte) 7, ClaimMapRenderer.subChunkToCursorCoord(15.9));
    }

    @Test
    void updateCheckerSemverComparison() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.3.0", "1.2.0"));
        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.2.1", "1.2.0"));
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.2.0", "1.2.0"));
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.1.9", "1.2.0"));
    }

    @Test
    void smallCapsPreservesFormattingCodes() {
        String converted = SmallCapsUtil.toSmallCaps("§aHallo <red>Welt</red>");
        assertTrue(converted.startsWith("§a"));
        assertTrue(converted.contains("<red>"));
        assertTrue(converted.contains("</red>"));
        assertNotEquals("§aHallo <red>Welt</red>", converted);
    }

    @Test
    void colorUtilsPreservesHexAndStripsAllFormats() {
        String grad = de.Z7534.ztone.clansystem.utils.ColorUtils.applyGradient("Clan", "#FF0000", "#0000FF");
        String translated = de.Z7534.ztone.clansystem.utils.ColorUtils.translateColors(grad);
        assertFalse(translated.contains("&x"), "translateColors must translate &x to §x");
        assertTrue(translated.contains("§x"));
        assertEquals("Test", de.Z7534.ztone.clansystem.utils.ColorUtils.stripColors("§a&B&#FF00AATest"));
    }

    @Test
    void economyParseAmountHandlesSuffixesAndDecimals() {
        assertEquals(10_000.0, de.Z7534.ztone.clansystem.managers.EconomyManager.parseAmount("10k"));
        assertEquals(1_500_000.0, de.Z7534.ztone.clansystem.managers.EconomyManager.parseAmount("1,5m"));
        assertNull(de.Z7534.ztone.clansystem.managers.EconomyManager.parseAmount("-50"));
    }

    @Test
    void deathChestDataLockAndExpiryCalculations() {
        long now = System.currentTimeMillis();
        var victim = java.util.UUID.randomUUID();
        var killer = java.util.UUID.randomUUID();

        var active = new de.Z7534.ztone.deathchest.model.DeathChestData(
                null, victim, "Victim", killer, "Killer",
                null, null, now, 30, 300, null, null, null);
        assertTrue(active.isKillerLocked());
        assertFalse(active.isExpired());
        assertTrue(active.getRemainingDespawnSeconds() > 0);

        var pve = new de.Z7534.ztone.deathchest.model.DeathChestData(
                null, victim, "Victim", null, null,
                null, null, now, 30, 300, null, null, null);
        assertFalse(pve.isKillerLocked());

        var expired = new de.Z7534.ztone.deathchest.model.DeathChestData(
                null, victim, "Victim", killer, "Killer",
                null, null, now - 400_000L, 30, 300, null, null, null);
        assertTrue(expired.isExpired());
        assertFalse(expired.isKillerLocked());
        assertEquals(0L, expired.getRemainingDespawnSeconds());
    }

    @Test
    void bundledStoneattackAndPvpMessagesContainRequiredKeys() throws Exception {
        try (var in = getClass().getClassLoader().getResourceAsStream("stoneattack/messages.yml")) {
            assertNotNull(in, "stoneattack/messages.yml missing from resources");
            var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            for (String key : java.util.List.of(
                    "general.player-not-found",
                    "leaderboard.excluded-add-success",
                    "leaderboard.excluded-remove-success",
                    "leaderboard.list-empty",
                    "leaderboard.height-invalid",
                    "leaderboard.tp-not-found",
                    "leaderboard.invalid-direction",
                    "leaderboard.reset-invalid-period"
            )) {
                assertNotNull(yml.getString(key), "Missing stoneattack message key: " + key);
            }
        }

        try (var in = getClass().getClassLoader().getResourceAsStream("pvpmanager/locale/messages_de.properties")) {
            assertNotNull(in, "pvpmanager/locale/messages_de.properties missing from resources");
            var props = new java.util.Properties();
            props.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            for (String key : java.util.List.of(
                    "Respawn_Protection_Started",
                    "Respawn_Protection_Attacker",
                    "Respawn_Protection_Victim",
                    "Respawn_Protection_Cannot_Attack",
                    "Loot_Protection_Winner_Notice",
                    "Loot_Protection_Pickup_Denied",
                    "Exp_Won",
                    "Exp_Stolen",
                    "Recycled_Item",
                    "Kill_Abuse_Warning"
            )) {
                String val = props.getProperty(key);
                assertNotNull(val, "Missing PvPManager locale key: " + key);
                assertFalse(val.isBlank(), "Blank PvPManager locale key: " + key);
            }
        }
    }

    @Test
    void dragonEggConfigAllowsClaimEntryAndContainerFilterSkipsNonContainers() throws Exception {
        try (var in = getClass().getClassLoader().getResourceAsStream("dragonegg/config.yml")) {
            assertNotNull(in, "dragonegg/config.yml missing from resources");
            var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            assertTrue(yml.getBoolean("allow-claim-entry", false),
                    "dragonegg/config.yml must allow claim entry by default");
            assertTrue(yml.getBoolean("egg.secured.fixed-lore", false),
                    "dragonegg/config.yml must enable fixed-lore by default");
        }

        // Placeholder normalization for fixed lore templates
        assertEquals("<gray>Von <player> am <date></gray>",
                de.Z7534.ztone.dragonegg.config.DragonEggConfig.normalizePlaceholders("<gray>Von {player} am %date%</gray>"));

        // Stable block key format for persistent placed DragonEggs
        var worldId = java.util.UUID.fromString("00000000-0000-0000-0000-000000000001");
        assertEquals("00000000-0000-0000-0000-000000000001:10:64:-20",
                de.Z7534.ztone.dragonegg.manager.DragonEggManager.blockKey(worldId, 10, 64, -20));

        // Container-Typen werden erkannt
        assertTrue(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("SHULKER_BOX"));
        assertTrue(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("RED_SHULKER_BOX"));
        assertTrue(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("BUNDLE"));
        assertTrue(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("BLUE_BUNDLE"));
        assertTrue(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("CHEST"));
        assertTrue(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("BARREL"));

        // Nicht-Container-Items (z. B. Werkzeuge/Rüstung) lösen keinen getItemMeta()-Aufruf aus
        assertFalse(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("NETHERITE_SWORD"));
        assertFalse(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("DIAMOND_PICKAXE"));
        assertFalse(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("STONE"));
        assertFalse(de.Z7534.ztone.dragonegg.manager.DragonEggManager.isContainerMaterialName("AIR"));
    }

    @Test
    void deathMessageWeaponNamePreservesAmpersandAndHexCodesWithReset() {
        var hexBold = net.kyori.adventure.text.Component.text("Drachenklinge")
                .color(net.kyori.adventure.text.format.TextColor.color(0xFF5500))
                .decorate(net.kyori.adventure.text.format.TextDecoration.BOLD);
        String formattedHex = de.Z7534.ztone.pvpmanager.listeners.EntityDeathListener
                .formatWeaponComponent(hexBold, "Mace");
        assertEquals("&#ff5500&lDrachenklinge&r", formattedHex);
        String colorizedHex = de.Z7534.ztone.pvpmanager.utils.ColorUtils.colorize(formattedHex);
        assertTrue(colorizedHex.contains("§x"), "Hex color must be translated");
        assertTrue(colorizedHex.endsWith("§r"), "Colorized weapon name must end with §r reset");

        // Literal &-codes typed in an anvil
        var anvilLiteral = net.kyori.adventure.text.Component.text("&c&lBlutklinge");
        String formattedAnvil = de.Z7534.ztone.pvpmanager.listeners.EntityDeathListener
                .formatWeaponComponent(anvilLiteral, "Mace");
        assertEquals("&c&lBlutklinge&r", formattedAnvil);
        assertEquals("§c§lBlutklinge§r", de.Z7534.ztone.pvpmanager.utils.ColorUtils.colorize(formattedAnvil));

        // Existing reset suffix is not duplicated
        assertEquals("&bMace&r", de.Z7534.ztone.pvpmanager.listeners.EntityDeathListener.ensureResetSuffix("&bMace&r"));

        // Fallback when no custom display name exists
        assertEquals("Mace&r", de.Z7534.ztone.pvpmanager.listeners.EntityDeathListener.formatWeaponComponent(null, "Mace"));
        assertEquals("Faust&r", de.Z7534.ztone.pvpmanager.listeners.EntityDeathListener.formatWeaponComponent(null, null));
    }

    @Test
    void itemStackerConfigAndFormattingWorkAsExpected() throws Exception {
        try (var in = getClass().getClassLoader().getResourceAsStream("itemstacker/config.yml")) {
            assertNotNull(in, "itemstacker/config.yml missing from resources");
            var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            assertEquals(-1, yml.getInt("max-stack-size", 0),
                    "itemstacker/config.yml must default to unlimited (-1)");
            assertEquals(de.Z7534.ztone.itemstacker.config.ItemStackerConfig.CURRENT_CONFIG_VERSION,
                    yml.getInt("config-version", 0),
                    "itemstacker/config.yml must define current config-version");
            assertTrue(yml.getBoolean("reset-despawn-timer-on-merge", false),
                    "itemstacker/config.yml must reset vanilla despawn timer on merge by default");
            assertTrue(yml.getBoolean("reset-despawn-timer-on-pickup", false),
                    "itemstacker/config.yml must reset vanilla despawn timer on partial pickup by default");
            assertTrue(yml.getBoolean("display.enabled", false),
                    "itemstacker/config.yml must enable display by default");
            assertEquals(2, yml.getInt("display.min-amount", 0));
            assertTrue(yml.getStringList("blacklist").contains("DRAGON_EGG"),
                    "itemstacker/config.yml must blacklist DRAGON_EGG by default");
        }

        assertEquals("Diamond Sword",
                de.Z7534.ztone.itemstacker.manager.ItemStackerManager.prettifyMaterial(org.bukkit.Material.DIAMOND_SWORD));
        assertEquals("1.250",
                de.Z7534.ztone.itemstacker.manager.ItemStackerManager.formatAmount(1250));

        var comp = de.Z7534.ztone.itemstacker.manager.ItemStackerManager.formatDisplay(
                "<gold><bold>{amount}x</bold></gold> <white>{item}</white>",
                250, "Ender Pearl", true);
        String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(comp);
        assertTrue(plain.contains("250"), "Display must contain formatted amount");
    }

    @Test
    void itemStackerConfigMigrationAndDespawnTimerReset() {
        // Legacy v1 config (without config-version, reset-despawn-timer-on-merge: false) migrates once to true
        var legacy = new org.bukkit.configuration.file.YamlConfiguration();
        legacy.set("reset-despawn-timer-on-merge", false);
        assertTrue(de.Z7534.ztone.itemstacker.config.ItemStackerConfig.migrateConfig(legacy));
        assertTrue(legacy.getBoolean("reset-despawn-timer-on-merge"));
        assertTrue(legacy.getBoolean("reset-despawn-timer-on-pickup"));
        assertEquals(de.Z7534.ztone.itemstacker.config.ItemStackerConfig.CURRENT_CONFIG_VERSION,
                legacy.getInt("config-version"));

        // Second run is a no-op
        assertFalse(de.Z7534.ztone.itemstacker.config.ItemStackerConfig.migrateConfig(legacy));

        // Explicit admin override to false on v2 config is preserved
        legacy.set("reset-despawn-timer-on-merge", false);
        assertFalse(de.Z7534.ztone.itemstacker.config.ItemStackerConfig.migrateConfig(legacy));
        assertFalse(legacy.getBoolean("reset-despawn-timer-on-merge"));
        assertFalse(de.Z7534.ztone.itemstacker.config.ItemStackerConfig.migrateConfig(null));

        // Normal aging item resets ticksLived (and CraftItem age) to 1
        var ticks = new java.util.concurrent.atomic.AtomicInteger(5500);
        var normalItem = mockItem(true, false, false, true, ticks);
        assertTrue(de.Z7534.ztone.itemstacker.manager.ItemStackerManager.resetDespawnTimer(normalItem));
        assertEquals(1, ticks.get());

        // Unlimited-lifetime, non-aging, invalid, dead, or null items are never touched
        var unlimitedTicks = new java.util.concurrent.atomic.AtomicInteger(5500);
        assertFalse(de.Z7534.ztone.itemstacker.manager.ItemStackerManager.resetDespawnTimer(
                mockItem(true, false, true, true, unlimitedTicks)));
        assertEquals(5500, unlimitedTicks.get());

        var nonAgingTicks = new java.util.concurrent.atomic.AtomicInteger(5500);
        assertFalse(de.Z7534.ztone.itemstacker.manager.ItemStackerManager.resetDespawnTimer(
                mockItem(true, false, false, false, nonAgingTicks)));
        assertEquals(5500, nonAgingTicks.get());

        var invalidTicks = new java.util.concurrent.atomic.AtomicInteger(5500);
        assertFalse(de.Z7534.ztone.itemstacker.manager.ItemStackerManager.resetDespawnTimer(
                mockItem(false, false, false, true, invalidTicks)));
        assertFalse(de.Z7534.ztone.itemstacker.manager.ItemStackerManager.resetDespawnTimer(
                mockItem(true, true, false, true, invalidTicks)));
        assertFalse(de.Z7534.ztone.itemstacker.manager.ItemStackerManager.resetDespawnTimer(null));
        assertEquals(5500, invalidTicks.get());
    }

    @Test
    void weaponNameSanitizationAndWebhookMasking() {
        String sanitized = de.Z7534.ztone.pvpmanager.listeners.EntityDeathListener
                .sanitizeWeaponName("<click:run_command:/op evil>Sword\n@a");
        assertFalse(sanitized.contains("<"));
        assertFalse(sanitized.contains(">"));
        assertFalse(sanitized.contains("\n"));
        assertFalse(sanitized.contains("@"));

        String tooLong = "A".repeat(120);
        assertTrue(de.Z7534.ztone.pvpmanager.listeners.EntityDeathListener.sanitizeWeaponName(tooLong).length() <= 64);

        String masked = de.Z7534.ztone.stonelog.discord.DiscordWebhookSender
                .maskWebhookUrl("https://discord.com/api/webhooks/123456789/super-secret-token-xyz");
        assertEquals("https://discord.com/api/webhooks/123456789/***", masked);
        assertFalse(masked.contains("super-secret-token-xyz"));
    }

    @Test
    void highTeamClaimOwnershipAndPermissionsAreStrictlyEnforced() throws Exception {
        var highTeamUuid = de.Z7534.ztone.claims.manager.ClaimManager.HIGHTEAM_OWNER_UUID;
        assertEquals("HIGHTEAM", de.Z7534.ztone.claims.manager.ClaimManager.HIGHTEAM_OWNER_NAME);
        assertTrue(de.Z7534.ztone.claims.manager.ClaimManager.isHighTeamOwner(highTeamUuid));
        assertFalse(de.Z7534.ztone.claims.manager.ClaimManager.isHighTeamOwner(java.util.UUID.randomUUID()));
        // Must never collide with an offline-mode player named "HIGHTEAM"
        var offlineNamedHighTeam = java.util.UUID.nameUUIDFromBytes(
                "OfflinePlayer:HIGHTEAM".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertNotEquals(offlineNamedHighTeam, highTeamUuid);

        var claim = new de.Z7534.ztone.claims.model.Claim(1L, highTeamUuid, "Claim #1", "world");
        assertTrue(de.Z7534.ztone.claims.manager.ClaimManager.isHighTeamClaim(claim));
        assertFalse(claim.isOwner(java.util.UUID.randomUUID()));
        assertFalse(claim.hasPermission(java.util.UUID.randomUUID(), de.Z7534.ztone.claims.model.ClaimPermission.BUILD));

        var opSender = mockSender(true, java.util.Set.of());
        var wildcardSender = mockSender(false, java.util.Set.of("*"));
        var staffOnlySender = mockSender(false, java.util.Set.of("claims.admin", "claims.admin.unclaim", "claims.admin.bypass"));
        var normalPlayer = mockSender(false, java.util.Set.of("claims.use"));

        assertTrue(de.Z7534.ztone.claims.manager.ClaimManager.canManageHighTeamClaim(opSender));
        assertTrue(de.Z7534.ztone.claims.manager.ClaimManager.canManageHighTeamClaim(wildcardSender));
        assertFalse(de.Z7534.ztone.claims.manager.ClaimManager.canManageHighTeamClaim(staffOnlySender));
        assertFalse(de.Z7534.ztone.claims.manager.ClaimManager.canManageHighTeamClaim(normalPlayer));
        assertFalse(de.Z7534.ztone.claims.manager.ClaimManager.canManageHighTeamClaim(null));

        try (var in = getClass().getClassLoader().getResourceAsStream("claims/messages.yml")) {
            assertNotNull(in, "claims/messages.yml missing from resources");
            var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            String denied = yml.getString("highteam-unclaim-denied");
            assertNotNull(denied, "Missing claims message key: highteam-unclaim-denied");
            assertFalse(denied.isBlank());
        }
    }

    @Test
    void clanInactivitySelectsLastOnlineMemberAndComputesPayoutSafely() {
        var leader = java.util.UUID.randomUUID();
        var olderMember = java.util.UUID.randomUUID();
        var latestMember = java.util.UUID.randomUUID();

        var seen = new java.util.LinkedHashMap<java.util.UUID, Long>();
        seen.put(leader, 1_700_000_000_000L);
        seen.put(olderMember, 1_699_000_000_000L);
        seen.put(latestMember, 1_705_000_000_000L);

        var picked = de.Z7534.ztone.clansystem.managers.ClanInactivityManager.selectMostRecentMember(seen, leader);
        assertNotNull(picked);
        assertEquals(latestMember, picked.uuid());
        assertEquals(1_705_000_000_000L, picked.lastSeen());

        // Tie-breaker prefers leader
        var tied = new java.util.LinkedHashMap<java.util.UUID, Long>();
        tied.put(olderMember, 1_705_000_000_000L);
        tied.put(leader, 1_705_000_000_000L);
        var tiedPicked = de.Z7534.ztone.clansystem.managers.ClanInactivityManager.selectMostRecentMember(tied, leader);
        assertNotNull(tiedPicked);
        assertEquals(leader, tiedPicked.uuid());

        // Empty member map falls back to leader
        var fallback = de.Z7534.ztone.clansystem.managers.ClanInactivityManager.selectMostRecentMember(java.util.Map.of(), leader);
        assertNotNull(fallback);
        assertEquals(leader, fallback.uuid());

        // Payout computation handles positive, rounding, zero, debt, NaN/Infinity
        assertEquals(1234.57, de.Z7534.ztone.clansystem.managers.ClanInactivityManager.computePayoutAmount(1234.567));
        assertEquals(500.0, de.Z7534.ztone.clansystem.managers.ClanInactivityManager.computePayoutAmount(500.0));
        assertEquals(0.0, de.Z7534.ztone.clansystem.managers.ClanInactivityManager.computePayoutAmount(0.0));
        assertEquals(0.0, de.Z7534.ztone.clansystem.managers.ClanInactivityManager.computePayoutAmount(0.001));
        assertEquals(0.0, de.Z7534.ztone.clansystem.managers.ClanInactivityManager.computePayoutAmount(-2500.0));
        assertEquals(0.0, de.Z7534.ztone.clansystem.managers.ClanInactivityManager.computePayoutAmount(Double.NaN));
        assertEquals(0.0, de.Z7534.ztone.clansystem.managers.ClanInactivityManager.computePayoutAmount(Double.POSITIVE_INFINITY));
    }

    @Test
    void clearLagConfigHasAutoClearToggleDefaultTrue() throws Exception {
        try (var in = getClass().getClassLoader().getResourceAsStream("clearlag/config.yml")) {
            assertNotNull(in, "clearlag/config.yml missing from resources");
            var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            assertTrue(yml.contains("auto-clear-enabled"), "clearlag/config.yml must define auto-clear-enabled");
            assertTrue(yml.getBoolean("auto-clear-enabled", false),
                    "clearlag/config.yml must default auto-clear-enabled to true");
        }
    }

    @Test
    void claimInactivitySupportsDecimalsWhileKeepingDefault40() throws Exception {
        try (var in = getClass().getClassLoader().getResourceAsStream("claims/config.yml")) {
            assertNotNull(in, "claims/config.yml missing from resources");
            var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            assertTrue(yml.getBoolean("inactivity-cleanup.enabled", false));
            assertEquals(40.0, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(
                    yml, "inactivity-cleanup.days", 40.0,
                    de.Z7534.ztone.claims.manager.ClaimInactivityManager.MIN_THRESHOLD_DAYS));
            assertEquals(60.0, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(
                    yml, "inactivity-cleanup.check-interval-minutes", 60.0,
                    de.Z7534.ztone.claims.manager.ClaimInactivityManager.MIN_CHECK_INTERVAL_MINUTES));
        }

        // Decimal parsing & safe fallbacks
        var customYml = new org.bukkit.configuration.file.YamlConfiguration();
        customYml.set("days-decimal", 0.0001);
        customYml.set("days-comma", "0,0001");
        customYml.set("days-zero", 0);
        customYml.set("days-neg", -5);
        customYml.set("days-invalid", "abc");
        customYml.set("days-tiny", 0.0000001);

        double minDays = de.Z7534.ztone.claims.manager.ClaimInactivityManager.MIN_THRESHOLD_DAYS;
        assertEquals(0.0001, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(customYml, "days-decimal", 40.0, minDays));
        assertEquals(0.0001, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(customYml, "days-comma", 40.0, minDays));
        assertEquals(40.0, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(customYml, "days-zero", 40.0, minDays));
        assertEquals(40.0, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(customYml, "days-neg", 40.0, minDays));
        assertEquals(40.0, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(customYml, "days-invalid", 40.0, minDays));
        assertEquals(40.0, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(customYml, "days-missing", 40.0, minDays));
        assertEquals(minDays, de.Z7534.ztone.claims.config.ConfigManager.parsePositiveDouble(customYml, "days-tiny", 40.0, minDays));

        // Threshold millis & interval ticks
        assertEquals(8_640L, de.Z7534.ztone.claims.manager.ClaimInactivityManager.toThresholdMillis(0.0001));
        assertEquals(40L * 86_400_000L, de.Z7534.ztone.claims.manager.ClaimInactivityManager.toThresholdMillis(40.0));
        assertEquals(40L * 86_400_000L, de.Z7534.ztone.claims.manager.ClaimInactivityManager.toThresholdMillis(0.0));
        assertEquals(1_000L, de.Z7534.ztone.claims.manager.ClaimInactivityManager.toThresholdMillis(0.0000001));

        assertEquals(72_000L, de.Z7534.ztone.claims.manager.ClaimInactivityManager.toCheckIntervalTicks(60.0));
        assertEquals(120L, de.Z7534.ztone.claims.manager.ClaimInactivityManager.toCheckIntervalTicks(0.1));
        assertEquals(60L, de.Z7534.ztone.claims.manager.ClaimInactivityManager.toCheckIntervalTicks(0.001));
        assertEquals(72_000L, de.Z7534.ztone.claims.manager.ClaimInactivityManager.toCheckIntervalTicks(0.0));

        // Clean plain-text formatting (no scientific notation, no trailing .0)
        assertEquals("40", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatDays(40.0));
        assertEquals("0.0001", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatDays(0.0001));
        assertEquals("1.5", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatDays(1.5));

        assertEquals("9 Sek.", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatOfflineDuration(9_000L));
        assertEquals("5 Min.", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatOfflineDuration(5 * 60_000L));
        assertEquals("3 Std.", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatOfflineDuration(3 * 3_600_000L));
        assertEquals("1 Tag", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatOfflineDuration(86_400_000L));
        assertEquals("40 Tage", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatOfflineDuration(40L * 86_400_000L));
        assertEquals("40 Tagen", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatOfflineDurationDative(40L * 86_400_000L));
        assertEquals("9 Sek.", de.Z7534.ztone.claims.manager.ClaimInactivityManager.formatOfflineDurationDative(9_000L));
    }

    @Test
    void clanLeaveCooldownDurationParserHandlesSecondsAndUnits() {
        assertEquals(300L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds(300, 86400L));
        assertEquals(86400L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds("24h", 300L));
        assertEquals(5400L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds("1.5h", 300L));
        assertEquals(5400L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds("1,5h", 300L));
        assertEquals(129600L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds("1d 12h", 300L));
        assertEquals(1800L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds("30m", 300L));
        assertEquals(0L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds(0, 300L));
        assertEquals(0L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds("0", 300L));
        assertEquals(86400L, de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds("invalid", 86400L));
    }

    @Test
    void clanPvpAndMutualAllyPvpRulesWorkStrictly() {
        var clanA = new de.Z7534.ztone.clansystem.models.Clan(1, "Alpha", java.util.UUID.randomUUID());
        var clanB = new de.Z7534.ztone.clansystem.models.Clan(2, "Beta", java.util.UUID.randomUUID());
        var clanC = new de.Z7534.ztone.clansystem.models.Clan(3, "Gamma", java.util.UUID.randomUUID());
        clanA.addAlly(clanB.getId());
        clanB.addAlly(clanA.getId());

        // Defaults: both Clan-PvP and Ally-PvP are OFF -> blocked
        assertFalse(clanA.isClanPvpEnabled());
        assertFalse(clanA.isAllyPvpEnabled());
        assertTrue(de.Z7534.ztone.clansystem.models.Clan.shouldBlockClanFriendlyFire(true, clanA));
        assertTrue(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(true, clanA, clanB));

        // Enabling Clan-PvP allows intra-clan PvP without unlocking Ally-PvP
        clanA.setClanPvpEnabled(true);
        assertFalse(de.Z7534.ztone.clansystem.models.Clan.shouldBlockClanFriendlyFire(true, clanA));
        assertTrue(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(true, clanA, clanB));

        // Ally-PvP requires BOTH allied clans to have it enabled
        clanA.setAllyPvpEnabled(true);
        assertTrue(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(true, clanA, clanB),
                "Ally PvP must stay blocked when only clanA enabled it");
        assertTrue(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(true, clanB, clanA),
                "Ally PvP must stay blocked symmetrically when only clanA enabled it");

        clanB.setAllyPvpEnabled(true);
        assertFalse(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(true, clanA, clanB),
                "Ally PvP must be allowed when BOTH allied clans enabled it");
        assertFalse(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(true, clanB, clanA));

        clanA.setAllyPvpEnabled(false);
        assertTrue(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(true, clanA, clanB),
                "Ally PvP must block again when only clanB enabled it");

        // Non-allied clans are never blocked by ally check
        assertFalse(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(true, clanA, clanC));

        // Global disable=false allows PvP regardless
        assertFalse(de.Z7534.ztone.clansystem.models.Clan.shouldBlockClanFriendlyFire(false, clanB));
        assertFalse(de.Z7534.ztone.clansystem.models.Clan.shouldBlockAllyFriendlyFire(false, clanA, clanB));
    }

    @Test
    void clanViewLogsPermissionAndAllCategoriesAndConfigKeysExist() throws Exception {
        var viewLogs = de.Z7534.ztone.clansystem.models.Permission.fromString("VIEW_LOGS");
        assertEquals(de.Z7534.ztone.clansystem.models.Permission.VIEW_LOGS, viewLogs);

        var rank = new de.Z7534.ztone.clansystem.models.ClanRank(1, 1, "Member", 5);
        var member = new de.Z7534.ztone.clansystem.models.ClanMember(java.util.UUID.randomUUID(), 1, 1);
        member.setRank(rank);
        assertFalse(member.hasPermission(viewLogs));

        rank.addPermission(viewLogs);
        assertTrue(member.hasPermission(viewLogs));

        var leader = new de.Z7534.ztone.clansystem.models.ClanMember(java.util.UUID.randomUUID(), 1, 1);
        leader.setLeader(true);
        assertTrue(leader.hasPermission(viewLogs));

        // Verify ClanLogGUI.nextFilter visits every single Category and loops back to null
        var visited = new java.util.LinkedHashSet<de.Z7534.ztone.clansystem.models.ClanActivityLog.Category>();
        var cur = de.Z7534.ztone.clansystem.gui.ClanLogGUI.nextFilter(null);
        while (cur != null) {
            assertTrue(visited.add(cur), "Duplicate category in filter cycle: " + cur);
            cur = de.Z7534.ztone.clansystem.gui.ClanLogGUI.nextFilter(cur);
        }
        assertEquals(java.util.Set.of(de.Z7534.ztone.clansystem.models.ClanActivityLog.Category.values()), visited);

        // Verify bundled clansystem config & messages contain required keys
        try (var in = getClass().getClassLoader().getResourceAsStream("clansystem/config.yml")) {
            assertNotNull(in, "clansystem/config.yml missing");
            var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            assertTrue(de.Z7534.ztone.clansystem.managers.ConfigManager.parseDurationSeconds(
                    yml.get("clan.leave-cooldown"), 0L) > 0L);
            var ranks = yml.getMapList("default-ranks");
            boolean coOwnerHasViewLogs = false;
            boolean memberHasViewLogs = false;
            for (var map : ranks) {
                String name = String.valueOf(map.get("name"));
                var perms = (java.util.List<?>) map.get("permissions");
                if ("Co. Owner".equalsIgnoreCase(name) && perms != null && perms.contains("VIEW_LOGS")) {
                    coOwnerHasViewLogs = true;
                }
                if ("Member".equalsIgnoreCase(name) && perms != null && perms.contains("VIEW_LOGS")) {
                    memberHasViewLogs = true;
                }
            }
            assertTrue(coOwnerHasViewLogs, "Co. Owner default rank must include VIEW_LOGS");
            assertFalse(memberHasViewLogs, "Member default rank must NOT include VIEW_LOGS");
        }

        try (var in = getClass().getClassLoader().getResourceAsStream("clansystem/messages.yml")) {
            assertNotNull(in, "clansystem/messages.yml missing");
            var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            for (String key : java.util.List.of(
                    "clan.create-cooldown",
                    "clan.join-cooldown",
                    "clan.target-join-cooldown",
                    "clan.leave-cooldown-applied",
                    "clan.log-no-permission",
                    "settings.clan-pvp-enabled",
                    "settings.clan-pvp-disabled",
                    "settings.ally-pvp-enabled",
                    "settings.ally-pvp-disabled",
                    "admin.cooldown-cleared",
                    "admin.cooldown-none",
                    "admin.cooldown-info"
            )) {
                assertNotNull(yml.getString(key), "Missing clansystem message key: " + key);
            }
        }
    }

    private static org.bukkit.entity.Item mockItem(
            boolean valid,
            boolean dead,
            boolean unlimitedLifetime,
            boolean willAge,
            java.util.concurrent.atomic.AtomicInteger ticksLived
    ) {
        return (org.bukkit.entity.Item) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.entity.Item.class.getClassLoader(),
                new Class<?>[]{org.bukkit.entity.Item.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isValid" -> valid;
                    case "isDead" -> dead;
                    case "isUnlimitedLifetime" -> unlimitedLifetime;
                    case "willAge" -> willAge;
                    case "getTicksLived" -> ticksLived.get();
                    case "setTicksLived" -> {
                        if (args != null && args.length == 1 && args[0] instanceof Integer v) {
                            ticksLived.set(v);
                        }
                        yield null;
                    }
                    default -> null;
                }
        );
    }

    private static org.bukkit.command.CommandSender mockSender(boolean op, java.util.Set<String> perms) {
        return (org.bukkit.command.CommandSender) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.command.CommandSender.class.getClassLoader(),
                new Class<?>[]{org.bukkit.command.CommandSender.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isOp" -> op;
                    case "hasPermission" -> {
                        if (args != null && args.length == 1 && args[0] instanceof String s) {
                            yield perms.contains(s);
                        }
                        yield false;
                    }
                    case "getName" -> op ? "OpAdmin" : "User";
                    default -> null;
                }
        );
    }

    @Test
    void testPlayRewardsRankDirectGroupMatchingNoHierarchy() {
        assertTrue(de.Z7534.ztone.playrewards.hook.LuckPermsHook.matchesDirectGroup("vip", "vip", java.util.List.of()));
        assertTrue(de.Z7534.ztone.playrewards.hook.LuckPermsHook.matchesDirectGroup("VIP", "vip", java.util.List.of()));
        assertTrue(de.Z7534.ztone.playrewards.hook.LuckPermsHook.matchesDirectGroup("mvp", "default", java.util.List.of("mvp")));
        // Keine Hierarchie: admin hat nicht direkt vip
        assertFalse(de.Z7534.ztone.playrewards.hook.LuckPermsHook.matchesDirectGroup("vip", "admin", java.util.List.of("admin")));
        assertFalse(de.Z7534.ztone.playrewards.hook.LuckPermsHook.matchesDirectGroup("default", "vip", java.util.List.of("vip")));
        assertFalse(de.Z7534.ztone.playrewards.hook.LuckPermsHook.matchesDirectGroup("", "vip", java.util.List.of("vip")));
        assertFalse(de.Z7534.ztone.playrewards.hook.LuckPermsHook.matchesDirectGroup(null, "vip", java.util.List.of("vip")));
    }

    @Test
    void testPlayRewardsWeeklyResetMondayCalculation() {
        java.time.LocalDate monday = java.time.LocalDate.of(2026, 12, 28);
        java.time.LocalDate tuesday = java.time.LocalDate.of(2026, 12, 29);
        java.time.LocalDate sunday = java.time.LocalDate.of(2027, 1, 3);
        java.time.LocalDate nextMonday = java.time.LocalDate.of(2027, 1, 4);

        assertEquals(monday, de.Z7534.ztone.playrewards.util.TimeUtil.getCurrentWeekStartMonday(monday));
        assertEquals(monday, de.Z7534.ztone.playrewards.util.TimeUtil.getCurrentWeekStartMonday(tuesday));
        assertEquals(monday, de.Z7534.ztone.playrewards.util.TimeUtil.getCurrentWeekStartMonday(sunday));
        assertEquals(nextMonday, de.Z7534.ztone.playrewards.util.TimeUtil.getCurrentWeekStartMonday(nextMonday));
        assertNotEquals(
                de.Z7534.ztone.playrewards.util.TimeUtil.getCurrentWeekStartMonday(sunday),
                de.Z7534.ztone.playrewards.util.TimeUtil.getCurrentWeekStartMonday(nextMonday)
        );
    }

    @Test
    void testPlayRewardsRanksYmlAndConfigParsing(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) throws Exception {
        try (var in = getClass().getClassLoader().getResourceAsStream("playrewards/rewards/ranks.yml")) {
            assertNotNull(in, "playrewards/rewards/ranks.yml missing");
            java.nio.file.Path rewardsDir = tempDir.resolve("rewards");
            java.nio.file.Files.createDirectories(rewardsDir);
            java.nio.file.Files.copy(in, rewardsDir.resolve("ranks.yml"));
        }

        var rankConfig = new de.Z7534.ztone.playrewards.config.RankConfig(tempDir.toFile());
        rankConfig.load();
        assertFalse(rankConfig.getRewards().isEmpty(), "ranks.yml should define default rank rewards");
        var vip = rankConfig.getReward("vip");
        assertNotNull(vip, "vip reward should exist");
        assertEquals("vip", vip.getRequiredLuckPermsGroup());
        assertTrue(vip.hasRequiredLuckPermsGroup());
        assertFalse(vip.getCommands().isEmpty());
    }

    @Test
    void testClaimPermissionFormattingAndClanAllyMasks() {
        int total = de.Z7534.ztone.claims.model.ClaimPermission.values().length;
        assertEquals("Alle (" + total + "/" + total + ")",
                de.Z7534.ztone.claims.model.ClaimPermission.formatMask(de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK));
        assertEquals("Keine (0/" + total + ")",
                de.Z7534.ztone.claims.model.ClaimPermission.formatMask(de.Z7534.ztone.claims.model.ClaimPermission.NONE_MASK));

        int partial = de.Z7534.ztone.claims.model.ClaimPermission.BUILD.bit()
                | de.Z7534.ztone.claims.model.ClaimPermission.CONTAINERS.bit();
        assertEquals(2, de.Z7534.ztone.claims.model.ClaimPermission.countEnabled(partial));
        assertEquals("Bauen, Container (2/" + total + ")",
                de.Z7534.ztone.claims.model.ClaimPermission.formatMask(partial));

        int updated = de.Z7534.ztone.claims.model.ClaimPermission.CONTAINERS.bit()
                | de.Z7534.ztone.claims.model.ClaimPermission.DOORS.bit();
        String diff = de.Z7534.ztone.claims.model.ClaimPermission.formatDiff(partial, updated);
        assertTrue(diff.contains("+Türen"), "Diff should list added permission: " + diff);
        assertTrue(diff.contains("-Bauen"), "Diff should list removed permission: " + diff);

        var owner = java.util.UUID.randomUUID();
        var clanMember = java.util.UUID.randomUUID();
        var allyMember = java.util.UUID.randomUUID();
        var stranger = java.util.UUID.randomUUID();
        var claim = new de.Z7534.ztone.claims.model.Claim(42L, owner, "Basis", "world");

        // Defaults: clan & ally trust disabled, masks default to ALL_MASK
        assertFalse(claim.isClanTrustEnabled());
        assertFalse(claim.isAllyTrustEnabled());
        assertEquals(de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK, claim.clanPermissionMask());
        assertEquals(de.Z7534.ztone.claims.model.ClaimPermission.ALL_MASK, claim.allyPermissionMask());
        assertFalse(claim.hasPermission(clanMember, de.Z7534.ztone.claims.model.ClaimPermission.BUILD, true, false));

        // Enable clan trust with restricted mask (CONTAINERS + DOORS only)
        claim.setClanTrustEnabled(true);
        claim.setClanPermissionMask(de.Z7534.ztone.claims.model.ClaimPermission.CONTAINERS.bit()
                | de.Z7534.ztone.claims.model.ClaimPermission.DOORS.bit());
        assertTrue(claim.hasPermission(clanMember, de.Z7534.ztone.claims.model.ClaimPermission.CONTAINERS, true, false));
        assertTrue(claim.hasPermission(clanMember, de.Z7534.ztone.claims.model.ClaimPermission.DOORS, true, false));
        assertFalse(claim.hasPermission(clanMember, de.Z7534.ztone.claims.model.ClaimPermission.BUILD, true, false));
        assertFalse(claim.hasPermission(stranger, de.Z7534.ztone.claims.model.ClaimPermission.CONTAINERS, false, false));

        // Enable ally trust with DOORS only
        claim.setAllyTrustEnabled(true);
        claim.setAllyPermissionMask(de.Z7534.ztone.claims.model.ClaimPermission.DOORS.bit());
        assertTrue(claim.hasPermission(allyMember, de.Z7534.ztone.claims.model.ClaimPermission.DOORS, false, true));
        assertFalse(claim.hasPermission(allyMember, de.Z7534.ztone.claims.model.ClaimPermission.CONTAINERS, false, true));

        // Banned player never gets clan/ally permission
        claim.banned().add(clanMember);
        assertFalse(claim.hasPermission(clanMember, de.Z7534.ztone.claims.model.ClaimPermission.CONTAINERS, true, false));

        // Verify ClaimLogGui filter cycle & line wrapping
        var visited = new java.util.LinkedHashSet<de.Z7534.ztone.claims.gui.ClaimLogGui.Filter>();
        var cur = de.Z7534.ztone.claims.gui.ClaimLogGui.Filter.ALL;
        for (int i = 0; i < de.Z7534.ztone.claims.gui.ClaimLogGui.Filter.values().length; i++) {
            assertTrue(visited.add(cur));
            cur = de.Z7534.ztone.claims.gui.ClaimLogGui.Filter.next(cur);
        }
        assertEquals(de.Z7534.ztone.claims.gui.ClaimLogGui.Filter.ALL, cur);
        assertTrue(de.Z7534.ztone.claims.gui.ClaimLogGui.wrapLines("Bauen, Eimer, Container, Türen, Redstone, Items, Mobs", 25).size() >= 2);
    }

    @Test
    void testClaimRepositoryClanAllyMasksAndExistingAccessLogMigration(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) {
        var logger = java.util.logging.Logger.getLogger("ClaimRepoTest");
        var db = new de.Z7534.ztone.claims.database.Database(logger, tempDir.toFile(), null, "claims_test.db", false);
        db.connect();
        try {
            assertTrue(db.isConnected());
            var repo = new de.Z7534.ztone.claims.database.ClaimRepository(db, logger);

            var owner = java.util.UUID.randomUUID();
            var trusted = java.util.UUID.randomUUID();
            var banned = java.util.UUID.randomUUID();
            var claim = new de.Z7534.ztone.claims.model.Claim(-1L, owner, "TestClaim", "world");
            claim.chunks().add(new de.Z7534.ztone.claims.model.ChunkPos("world", 1, 2));
            claim.setClanTrustEnabled(true);
            claim.setClanPermissionMask(de.Z7534.ztone.claims.model.ClaimPermission.BUILD.bit()
                    | de.Z7534.ztone.claims.model.ClaimPermission.DOORS.bit());
            claim.setAllyTrustEnabled(true);
            claim.setAllyPermissionMask(de.Z7534.ztone.claims.model.ClaimPermission.DOORS.bit());
            claim.setVisitorPermissionMask(de.Z7534.ztone.claims.model.ClaimPermission.SIT.bit());
            claim.setBanAll(true);

            long id = repo.insertClaim(claim);
            assertTrue(id > 0);
            repo.setTrust(id, trusted, de.Z7534.ztone.claims.model.ClaimPermission.CONTAINERS.bit());
            repo.setManager(id, trusted);
            repo.setBan(id, banned);

            // Reload from SQLite and verify clan/ally masks persisted
            var loaded = repo.loadAll();
            assertEquals(1, loaded.size());
            var reloaded = loaded.get(0);
            assertTrue(reloaded.isClanTrustEnabled());
            assertEquals(claim.clanPermissionMask(), reloaded.clanPermissionMask());
            assertTrue(reloaded.isAllyTrustEnabled());
            assertEquals(claim.allyPermissionMask(), reloaded.allyPermissionMask());

            // Update masks directly
            int newClanMask = de.Z7534.ztone.claims.model.ClaimPermission.REDSTONE.bit();
            repo.updateClanPermissionMask(id, newClanMask);
            assertEquals(newClanMask, repo.loadAll().get(0).clanPermissionMask());

            // Migrate existing access data into claims_logs (once)
            int migrated = repo.migrateExistingAccessToLogs();
            assertEquals(7, migrated, "Expected 7 baseline log entries (trust, manager, clan, ally, visitor, ban, ban_all)");

            // Second run must be strictly idempotent (0 new entries)
            assertEquals(0, repo.migrateExistingAccessToLogs());

            // Filtered queries return exact category entries
            var trustLogs = repo.getLogsForClaim(id, de.Z7534.ztone.claims.gui.ClaimLogGui.Filter.TRUST.actions(), 50);
            assertEquals(5, trustLogs.size());
            var banLogs = repo.getLogsForClaim(id, de.Z7534.ztone.claims.gui.ClaimLogGui.Filter.BAN.actions(), 50);
            assertEquals(2, banLogs.size());
        } finally {
            db.close();
        }
    }
}
