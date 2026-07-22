package com.trident.lands.config;

import com.trident.lands.api.ConfigService;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public final class ConfigManager implements ConfigService {

    private final JavaPlugin plugin;
    private final AtomicReference<LandsConfig> configRef = new AtomicReference<>();

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
        reload();
    }

    @Override
    public LandsConfig current() {
        return configRef.get();
    }

    @Override
    public void reload() {
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        LandsConfig loaded = new LandsConfig(
                new LandsConfig.DatabaseSettings(
                        cfg.getString("database.type", "SQLITE"),
                        cfg.getString("database.sqlite-file", "lands.db"),
                        new LandsConfig.MysqlSettings(
                                cfg.getString("database.mysql.host", "localhost"),
                                cfg.getInt("database.mysql.port", 3306),
                                cfg.getString("database.mysql.database", "tridentlands"),
                                cfg.getString("database.mysql.username", "root"),
                                cfg.getString("database.mysql.password", "password"),
                                cfg.getInt("database.mysql.pool-size", 10)
                        )
                ),
                new LandsConfig.ClaimSettings(
                        cfg.getDouble("claims.cost-per-chunk", 100.0),
                        cfg.getDouble("claims.expansion-cost", 100.0),
                        cfg.getInt("claims.max-chunks-per-player", 50),
                        cfg.getInt("claims.max-claims-per-player", 5),
                        cfg.getInt("claims.max-chunks-per-world", 100000),
                        cfg.getBoolean("claims.auto-claim-enabled", true),
                        cfg.getBoolean("claims.save-on-gui-change", true)
                ),
                new LandsConfig.TeleportSettings(
                        cfg.getInt("teleport.delay", 5),
                        cfg.getBoolean("teleport.combat-block", true),
                        cfg.getBoolean("teleport.safe-teleport", true)
                ),
                new LandsConfig.ProtectionSettings(
                        cfg.getBoolean("protection.block-break", true),
                        cfg.getBoolean("protection.block-place", true),
                        cfg.getBoolean("protection.container-access", true),
                        cfg.getBoolean("protection.door-use", true),
                        cfg.getBoolean("protection.redstone-use", true)
                ),
                new LandsConfig.VisualSettings(
                        cfg.getBoolean("visual.border-particles", true),
                        cfg.getInt("visual.border-duration", 10)
                ),
                new LandsConfig.MessageSettings(
                        new LandsConfig.MessageFormat(
                                cfg.getString("messages.enter.text", "&aEntering claim"),
                                cfg.getString("messages.enter.title", "&aClaim"),
                                cfg.getString("messages.enter.subtitle", ""),
                                cfg.getString("messages.enter.actionbar", "")
                        ),
                        new LandsConfig.MessageFormat(
                                cfg.getString("messages.leave.text", "&7Leaving claim"),
                                cfg.getString("messages.leave.title", "&7Wilderness"),
                                cfg.getString("messages.leave.subtitle", ""),
                                cfg.getString("messages.leave.actionbar", "")
                        )
                ),
                new LandsConfig.FlagDefaults(
                        cfg.getBoolean("flags.pvp", false),
                        cfg.getBoolean("flags.mob-spawn", true),
                        cfg.getBoolean("flags.fire-spread", false),
                        cfg.getBoolean("flags.redstone", true),
                        cfg.getBoolean("flags.chest-access", true),
                        cfg.getBoolean("flags.villager-trading", true),
                        cfg.getBoolean("flags.explosions", false),
                        cfg.getBoolean("flags.item-pickup", true)
                ),
                new LandsConfig.EconomySettings(
                        cfg.getBoolean("economy.enabled", true),
                        cfg.getDouble("economy.claim-cost", 100.0),
                        cfg.getDouble("economy.expansion-cost", 100.0),
                        cfg.getDouble("economy.upgrade-cost", 500.0)
                ),
                new LandsConfig.TaxSettings(
                        cfg.getBoolean("tax.enabled", true),
                        cfg.getDouble("tax.cost-per-chunk", 10.0),
                        cfg.getInt("tax.interval-hours", 24),
                        cfg.getInt("tax.unpaid-grace-hours", 48)
                ),
                new LandsConfig.AbandonSettings(
                        cfg.getBoolean("abandon.enabled", true),
                        cfg.getInt("abandon.inactivity-days", 30)
                ),
                new LandsConfig.MarketplaceSettings(
                        cfg.getBoolean("marketplace.enabled", true),
                        cfg.getBoolean("marketplace.allow-abandoned-purchase", true)
                ),
                new LandsConfig.MapSettings(
                        cfg.getInt("map.size", 5),
                        new LandsConfig.WebMapSettings(cfg.getBoolean("map.dynmap.enabled", false)),
                        new LandsConfig.WebMapSettings(cfg.getBoolean("map.bluemap.enabled", false))
                ),
                new LandsConfig.WorldSettings(loadWorlds(cfg)),
                new LandsConfig.UpgradeSettings(loadUpgrades(cfg)),
                new LandsConfig.NameSettings(
                        cfg.getInt("names.max-length", 24)
                ),
                new LandsConfig.IconSettings(
                        cfg.getStringList("icons.available").isEmpty()
                                ? java.util.List.of("farm", "castle", "mine", "village", "tower")
                                : cfg.getStringList("icons.available")
                ),
                new LandsConfig.AntiGriefSettings(
                        cfg.getBoolean("antigrief.enabled", true),
                        cfg.getInt("antigrief.block-break-threshold", 50),
                        cfg.getInt("antigrief.tnt-threshold", 10),
                        cfg.getInt("antigrief.lava-threshold", 10),
                        cfg.getInt("antigrief.container-threshold", 20),
                        cfg.getInt("antigrief.window-seconds", 60)
                ),
                new LandsConfig.PowerSettings(
                        cfg.getBoolean("power.enabled", false),
                        cfg.getInt("power.power-per-player", 10),
                        cfg.getInt("power.power-per-claim", 5)
                ),
                new LandsConfig.EventSettings(loadEventMultipliers(cfg)),
                new LandsConfig.BorderSettings(
                        cfg.getString("border.mode", "PARTICLE"),
                        cfg.getInt("border.duration-seconds", 10),
                        cfg.getBoolean("border.show-corners", true),
                        cfg.getInt("border.height", 5)
                ),
                new LandsConfig.LangSettings(
                        cfg.getString("lang.default", "en_US")
                ),
                new LandsConfig.BackupSettings(
                        cfg.getString("backup.folder", "backups"),
                        cfg.getInt("backup.retention-count", 20),
                        cfg.getBoolean("backup.include-logs", false),
                        cfg.getInt("backup.auto-hours", 0)
                ),
                new LandsConfig.DebugSettings(
                        cfg.getBoolean("debug.enabled", false)
                )
        );
        configRef.set(loaded);
    }

    @Override
    public void save() {
        plugin.saveConfig();
    }

    private Map<String, Boolean> loadWorlds(FileConfiguration cfg) {
        Map<String, Boolean> worlds = new HashMap<>();
        ConfigurationSection section = cfg.getConfigurationSection("worlds");
        if (section == null) {
            worlds.put("world", true);
            worlds.put("world_nether", false);
            worlds.put("world_the_end", false);
            return worlds;
        }
        for (String key : section.getKeys(false)) {
            worlds.put(key, section.getBoolean(key, true));
        }
        return worlds;
    }

    private Map<Integer, LandsConfig.UpgradeTier> loadUpgrades(FileConfiguration cfg) {
        Map<Integer, LandsConfig.UpgradeTier> upgrades = new HashMap<>();
        ConfigurationSection section = cfg.getConfigurationSection("upgrades.tiers");
        if (section == null) {
            upgrades.put(1, new LandsConfig.UpgradeTier(4, 5, false, 1, 0));
            upgrades.put(2, new LandsConfig.UpgradeTier(9, 10, false, 2, 500));
            upgrades.put(3, new LandsConfig.UpgradeTier(16, 15, true, 3, 1000));
            upgrades.put(4, new LandsConfig.UpgradeTier(25, 20, true, 4, 2000));
            return upgrades;
        }
        for (String tierKey : section.getKeys(false)) {
            int tier;
            try {
                tier = Integer.parseInt(tierKey);
            } catch (NumberFormatException ignored) {
                continue;
            }
            String base = "upgrades.tiers." + tierKey + ".";
            upgrades.put(tier, new LandsConfig.UpgradeTier(
                    cfg.getInt(base + "max-chunks", 4),
                    cfg.getInt(base + "max-members", 5),
                    cfg.getBoolean(base + "allow-special-flags", false),
                    cfg.getInt(base + "protection-strength", 1),
                    cfg.getDouble(base + "cost", 500.0)
            ));
        }
        return upgrades;
    }

    private Map<String, Double> loadEventMultipliers(FileConfiguration cfg) {
        Map<String, Double> multipliers = new HashMap<>();
        ConfigurationSection events = cfg.getConfigurationSection("events");
        if (events == null) {
            multipliers.put("double-claim", 2.0);
            multipliers.put("free-claim-day", 0.0);
            multipliers.put("war-weekend", 1.0);
            return multipliers;
        }
        for (String key : events.getKeys(false)) {
            multipliers.put(key, cfg.getDouble("events." + key + ".multiplier", 1.0));
        }
        return multipliers;
    }
}
