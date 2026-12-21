package de.Z7534.ztone.pvpmanager.managers;

import de.Z7534.ztone.pvpmanager.Pvpmanager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class LocaleManager {

    private final Pvpmanager plugin;
    private final Properties messages = new Properties();
    private String activeLocale = "de";

    public LocaleManager(Pvpmanager plugin) {
        this.plugin = plugin;
    }

    public void load() {
        String requested = plugin.getConfigManager().config().getString("General Settings.Locale", "de");
        requested = requested == null ? "de" : requested.toLowerCase();
        messages.clear();

        if (!loadLocale(requested)) {
            if (!requested.equalsIgnoreCase("de")) {
                plugin.getLogger().warning("Sprachdatei für '" + requested
                        + "' nicht gefunden - falle auf Deutsch (de) zurück.");
            }
            loadLocale("de");
            activeLocale = "de";
        } else {
            activeLocale = requested;
        }
    }

    private boolean loadLocale(String locale) {
        File pvpFolder = new File(plugin.getDataFolder(), "pvpmanager");
        File externalFile = new File(pvpFolder, "locale/messages_" + locale + ".properties");

        if (!externalFile.exists()) {
            File legacyFile = new File(plugin.getDataFolder(), "locale/messages_" + locale + ".properties");
            if (legacyFile.exists()) {
                externalFile = legacyFile;
            }
        }

        try {
            Properties defaults = loadDefaultsFromJar(locale);
            if (externalFile.exists()) {
                try (InputStream in = new java.io.FileInputStream(externalFile);
                     InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    messages.load(reader);
                }
                if (!defaults.isEmpty()) {
                    syncMissingKeys(externalFile, defaults);
                }
                return true;
            }

            if (defaults.isEmpty()) {
                return false;
            }
            messages.putAll(defaults);
            plugin.saveResource("pvpmanager/locale/messages_" + locale + ".properties", false);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Konnte Sprachdatei '" + locale + "' nicht laden: " + exception.getMessage());
            return false;
        }
    }

    private Properties loadDefaultsFromJar(String locale) throws IOException {
        Properties defaults = new Properties();
        String resourcePath = "pvpmanager/locale/messages_" + locale + ".properties";
        InputStream in = plugin.getResource(resourcePath);
        if (in == null) {
            resourcePath = "locale/messages_" + locale + ".properties";
            in = plugin.getResource(resourcePath);
        }
        if (in != null) {
            try (InputStream stream = in;
                 InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                defaults.load(reader);
            }
        }
        return defaults;
    }

    private void syncMissingKeys(File externalFile, Properties defaults) {
        StringBuilder appended = new StringBuilder();
        int added = 0;
        for (String key : defaults.stringPropertyNames()) {
            if (!messages.containsKey(key)) {
                String val = defaults.getProperty(key, "");
                messages.setProperty(key, val);
                appended.append('\n').append(key).append(" = ").append(val);
                added++;
            }
        }
        if (added > 0) {
            try (OutputStreamWriter writer = new OutputStreamWriter(
                    new FileOutputStream(externalFile, true), StandardCharsets.UTF_8)) {
                writer.write("\n# Automatisch ergaenzte Nachrichten-Keys");
                writer.write(appended.toString());
                writer.write('\n');
                plugin.getLogger().info("PvPManager Locale-Sync: " + added + " fehlende Keys in " + externalFile.getName() + " ergänzt.");
            } catch (IOException e) {
                plugin.getLogger().warning("Konnte fehlende Locale-Keys nicht speichern: " + e.getMessage());
            }
        }
    }

    public String raw(String key) {
        if (plugin.getClansystem() != null && plugin.getClansystem().getMessageManager() != null) {
            String fromYaml = plugin.getClansystem().getMessageManager().getRawOrNull("pvpmanager." + key);
            if (fromYaml != null && !fromYaml.isEmpty()) {
                return fromYaml;
            }
        }
        return messages.getProperty(key, "");
    }

    public String activeLocale() {
        return activeLocale;
    }

    public void reload() {
        load();
    }
}
