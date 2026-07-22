package me.mork.core.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class SafeConfigLoader {

    private SafeConfigLoader() {
    }

    public static void ensureAndMerge(JavaPlugin plugin, String resourcePath) {
        File target = new File(plugin.getDataFolder(), resourcePath);
        if (!target.exists()) {
            plugin.saveResource(resourcePath, false);
            return;
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(target);
        boolean changed = false;

        try (InputStream in = plugin.getResource(resourcePath)) {
            if (in == null) {
                return;
            }

            FileConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(in, StandardCharsets.UTF_8)
            );

            changed = mergeMissing(defaults, config, "");
            if (changed) {
                config.save(target);
            }
        } catch (IOException ex) {
            plugin.getLogger().warning("Failed to merge missing keys for " + resourcePath + ": " + ex.getMessage());
        }
    }

    private static boolean mergeMissing(ConfigurationSection source, ConfigurationSection target, String path) {
        boolean changed = false;
        for (String key : source.getKeys(false)) {
            String full = path.isEmpty() ? key : path + "." + key;
            if (!target.contains(key)) {
                target.set(key, source.get(key));
                changed = true;
                continue;
            }

            Object sourceValue = source.get(key);
            Object targetValue = target.get(key);
            if (sourceValue instanceof ConfigurationSection sourceSection
                    && targetValue instanceof ConfigurationSection targetSection) {
                if (mergeMissing(sourceSection, targetSection, full)) {
                    changed = true;
                }
            }
        }
        return changed;
    }
}
