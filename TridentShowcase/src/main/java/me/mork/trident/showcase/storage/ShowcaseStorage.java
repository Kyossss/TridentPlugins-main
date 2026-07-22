package me.mork.trident.showcase.storage;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.model.CatalogItem;
import me.mork.trident.showcase.model.PlacedShowcase;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public final class ShowcaseStorage {

    private final TridentShowcase plugin;
    private final File file;
    private final Map<String, CatalogItem> catalog = new LinkedHashMap<>();
    private final Map<UUID, PlacedShowcase> showcases = new LinkedHashMap<>();

    public ShowcaseStorage(TridentShowcase plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.file = new File(plugin.getDataFolder(), "menu.yml");
    }

    public synchronized Map<String, CatalogItem> catalogView() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(catalog));
    }

    public synchronized List<CatalogItem> catalogList() {
        return new ArrayList<>(catalog.values());
    }

    public synchronized CatalogItem catalog(String key) {
        return catalog.get(key);
    }

    public synchronized void putCatalog(CatalogItem item) {
        catalog.put(item.key(), item);
        save();
    }

    /**
     * Removes a catalog entry only. Call {@link me.mork.trident.showcase.service.ShowcaseManager#removePlaced}
     * for each related placement first.
     */
    public synchronized boolean removeCatalog(String key) {
        if (catalog.remove(key) == null) {
            return false;
        }
        save();
        return true;
    }

    public synchronized PlacedShowcase showcase(UUID placementId) {
        return showcases.get(placementId);
    }

    public synchronized void putShowcase(PlacedShowcase placed) {
        showcases.put(placed.placementId(), placed);
        save();
    }

    public synchronized void removeShowcase(UUID placementId) {
        showcases.remove(placementId);
        save();
    }

    public synchronized List<PlacedShowcase> showcasesForCatalog(String catalogKey) {
        List<PlacedShowcase> list = new ArrayList<>();
        for (PlacedShowcase ps : showcases.values()) {
            if (ps.catalogKey().equals(catalogKey)) {
                list.add(ps);
            }
        }
        return list;
    }

    public synchronized List<PlacedShowcase> allShowcases() {
        return new ArrayList<>(showcases.values());
    }

    public void load() {
        if (!file.exists()) {
            plugin.saveResource("menu.yml", false);
        }
        FileConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        synchronized (this) {
            catalog.clear();
            showcases.clear();
            ConfigurationSection catSec = yaml.getConfigurationSection("catalog");
            if (catSec != null) {
                for (String key : catSec.getKeys(false)) {
                    ConfigurationSection e = catSec.getConfigurationSection(key);
                    if (e == null) {
                        continue;
                    }
                    String display = e.getString("display-name", key);
                    String nexo = e.getString("nexo-id", "");
                    long price = e.getLong("price", 0);
                    int stock = e.getInt("stock", -1);
                    catalog.put(key, new CatalogItem(key, display, nexo, price, stock));
                }
            }
            ConfigurationSection shSec = yaml.getConfigurationSection("showcases");
            if (shSec != null) {
                for (String idStr : shSec.getKeys(false)) {
                    UUID placementId;
                    try {
                        placementId = UUID.fromString(idStr);
                    } catch (IllegalArgumentException ex) {
                        continue;
                    }
                    ConfigurationSection e = shSec.getConfigurationSection(idStr);
                    if (e == null) {
                        continue;
                    }
                    String catalogKey = e.getString("catalog-key", "");
                    String worldName = e.getString("world", "");
                    double x = e.getDouble("x");
                    double y = e.getDouble("y");
                    double z = e.getDouble("z");
                    World world = Bukkit.getWorld(worldName);
                    if (world == null || catalogKey.isBlank()) {
                        continue;
                    }
                    UUID entityId = null;
                    String eu = e.getString("entity-uuid");
                    if (eu != null && !eu.isBlank()) {
                        try {
                            entityId = UUID.fromString(eu);
                        } catch (IllegalArgumentException ignored) {
                            entityId = null;
                        }
                    }
                    Location loc = new Location(world, x, y, z);
                    showcases.put(placementId, new PlacedShowcase(placementId, catalogKey, loc, entityId));
                }
            }
        }
    }

    public synchronized void save() {
        FileConfiguration yaml = new YamlConfiguration();
        for (CatalogItem item : catalog.values()) {
            String p = "catalog." + item.key();
            yaml.set(p + ".display-name", item.displayName());
            yaml.set(p + ".nexo-id", item.nexoId());
            yaml.set(p + ".price", item.price());
            yaml.set(p + ".stock", item.stock());
        }
        for (PlacedShowcase ps : showcases.values()) {
            String p = "showcases." + ps.placementId();
            yaml.set(p + ".catalog-key", ps.catalogKey());
            yaml.set(p + ".world", ps.location().getWorld().getName());
            yaml.set(p + ".x", ps.location().getX());
            yaml.set(p + ".y", ps.location().getY());
            yaml.set(p + ".z", ps.location().getZ());
            if (ps.entityId() != null) {
                yaml.set(p + ".entity-uuid", ps.entityId().toString());
            }
        }
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Failed to save menu.yml: " + ex.getMessage());
        }
    }
}
