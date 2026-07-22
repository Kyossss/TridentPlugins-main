package com.trident.lands.lang;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight localization service with placeholder replacement.
 */
public final class LangService {

    private final JavaPlugin plugin;
    private final File langFolder;
    private final Map<String, YamlConfiguration> bundles = new ConcurrentHashMap<>();
    private volatile String defaultLang = "en_US";

    public LangService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.langFolder = new File(plugin.getDataFolder(), "lang");
    }

    public void reload(String defaultLang) {
        this.defaultLang = defaultLang;
        if (!langFolder.exists()) {
            langFolder.mkdirs();
        }
        saveLegacyMessages();
        saveBundled("en_US.yml");
        saveBundled("es_ES.yml");
        saveBundled("de_DE.yml");

        bundles.clear();
        File[] files = langFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }
        for (File file : files) {
            String key = file.getName().replace(".yml", "").toLowerCase(Locale.ROOT);
            bundles.put(key, YamlConfiguration.loadConfiguration(file));
        }
        File legacy = new File(plugin.getDataFolder(), "messages.yml");
        if (legacy.exists()) {
            bundles.putIfAbsent("messages", YamlConfiguration.loadConfiguration(legacy));
        }
    }

    public String message(String key) {
        return message(defaultLang, key, Map.of());
    }

    public String message(String key, Map<String, String> placeholders) {
        return message(defaultLang, key, placeholders);
    }

    public String message(String lang, String key, Map<String, String> placeholders) {
        YamlConfiguration bundle = bundles.getOrDefault(normalize(lang), bundles.get(normalize(defaultLang)));
        if (bundle == null) {
            return key;
        }
        String raw = bundle.getString(key, key);
        String result = raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }

    private void saveBundled(String fileName) {
        File target = new File(langFolder, fileName);
        if (!target.exists()) {
            plugin.saveResource("lang/" + fileName, false);
        }
    }

    private void saveLegacyMessages() {
        File legacy = new File(plugin.getDataFolder(), "messages.yml");
        if (!legacy.exists()) {
            plugin.saveResource("messages.yml", false);
        }
    }

    private String normalize(String lang) {
        return lang == null ? defaultLang : lang.trim().toLowerCase(Locale.ROOT).replace('-', '_');
    }
}
