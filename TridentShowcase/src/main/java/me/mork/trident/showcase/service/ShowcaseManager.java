package me.mork.trident.showcase.service;

import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.config.ShowcaseConfig;
import me.mork.trident.showcase.model.CatalogItem;
import me.mork.trident.showcase.model.PlacedShowcase;
import me.mork.trident.showcase.nexo.NexoUtil;
import me.mork.trident.showcase.storage.ShowcaseStorage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

public final class ShowcaseManager {

    private final TridentShowcase plugin;
    private final ShowcaseStorage storage;
    private final ShowcaseConfig config;
    private final NamespacedKey placementKey;
    private final Map<UUID, ArmorStand> standByPlacement = new ConcurrentHashMap<>();
    private BukkitTask rotationTask;

    public ShowcaseManager(TridentShowcase plugin, ShowcaseStorage storage, ShowcaseConfig config) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.config = Objects.requireNonNull(config, "config");
        this.placementKey = new NamespacedKey(plugin, "placement");
    }

    public NamespacedKey placementKey() {
        return placementKey;
    }

    public static String normalizeCatalogKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
    }

    public void startup() {
        NexoUtil.init();
        for (PlacedShowcase ps : storage.allShowcases()) {
            spawnOrRecover(ps);
        }
        double step = config.rotationPerTick();
        if (step != 0) {
            rotationTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickRotation, 1L, 1L);
        }
    }

    public void shutdown() {
        if (rotationTask != null) {
            rotationTask.cancel();
            rotationTask = null;
        }
        for (ArmorStand stand : standByPlacement.values()) {
            if (stand.isValid()) {
                stand.remove();
            }
        }
        standByPlacement.clear();
    }

    public void reloadFromDisk() {
        if (rotationTask != null) {
            rotationTask.cancel();
            rotationTask = null;
        }
        for (ArmorStand stand : standByPlacement.values()) {
            if (stand.isValid()) {
                stand.remove();
            }
        }
        standByPlacement.clear();
        storage.load();
        for (PlacedShowcase ps : storage.allShowcases()) {
            spawnOrRecover(ps);
        }
        double step = config.rotationPerTick();
        if (step != 0) {
            rotationTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickRotation, 1L, 1L);
        }
    }

    public PlacedShowcase resolveByEntity(Entity entity) {
        if (!(entity instanceof ArmorStand stand)) {
            return null;
        }
        String raw = stand.getPersistentDataContainer().get(placementKey, PersistentDataType.STRING);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        UUID placementId;
        try {
            placementId = UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
        return storage.showcase(placementId);
    }

    public void spawnOrRecover(PlacedShowcase ps) {
        CatalogItem cat = storage.catalog(ps.catalogKey());
        if (cat == null) {
            return;
        }
        if (ps.entityId() != null) {
            Entity existing = Bukkit.getEntity(ps.entityId());
            if (existing instanceof ArmorStand stand && stand.isValid()) {
                String tag = stand.getPersistentDataContainer().get(placementKey, PersistentDataType.STRING);
                if (ps.placementId().toString().equals(tag)) {
                    configureStand(stand, cat);
                    standByPlacement.put(ps.placementId(), stand);
                    return;
                }
            }
        }
        Location loc = ps.location().clone();
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        world.getChunkAt(loc).load();
        ArmorStand stand = (ArmorStand) world.spawnEntity(loc, EntityType.ARMOR_STAND);
        stand.getPersistentDataContainer().set(placementKey, PersistentDataType.STRING, ps.placementId().toString());
        configureStand(stand, cat);
        ps.setEntityId(stand.getUniqueId());
        standByPlacement.put(ps.placementId(), stand);
        storage.putShowcase(ps);
    }

    private void configureStand(ArmorStand stand, CatalogItem cat) {
        stand.setGravity(false);
        stand.setInvisible(true);
        stand.setSmall(false);
        stand.setArms(false);
        stand.setBasePlate(false);
        stand.setMarker(false);
        stand.setPersistent(true);
        stand.setCanMove(false);
        ItemStack helmet = NexoUtil.createItem(cat.nexoId());
        if (helmet != null) {
            stand.getEquipment().setHelmet(helmet.clone());
        }
        stand.setCustomNameVisible(false);
    }

    private void tickRotation() {
        double step = config.rotationPerTick();
        if (step == 0) {
            return;
        }
        Iterator<Map.Entry<UUID, ArmorStand>> it = standByPlacement.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ArmorStand> e = it.next();
            ArmorStand stand = e.getValue();
            if (!stand.isValid()) {
                it.remove();
                continue;
            }
            float yaw = stand.getLocation().getYaw() + (float) step;
            stand.setRotation(yaw, 0f);
        }
    }

    public boolean placeShowcase(Location blockLocation, String catalogKey) {
        CatalogItem cat = storage.catalog(catalogKey);
        if (cat == null) {
            return false;
        }
        World world = blockLocation.getWorld();
        if (world == null) {
            return false;
        }
        Location center = blockLocation.clone().add(0.5, config.displayYOffset(), 0.5);
        UUID placementId = UUID.randomUUID();
        PlacedShowcase ps = new PlacedShowcase(placementId, catalogKey, center, null);
        storage.putShowcase(ps);
        spawnOrRecover(ps);
        return true;
    }

    public void removePlaced(UUID placementId, boolean dropFromStorage) {
        ArmorStand stand = standByPlacement.remove(placementId);
        if (stand != null && stand.isValid()) {
            stand.remove();
        }
        if (dropFromStorage) {
            storage.removeShowcase(placementId);
        }
    }

    public void refreshStandItem(String catalogKey) {
        CatalogItem cat = storage.catalog(catalogKey);
        if (cat == null) {
            return;
        }
        for (PlacedShowcase ps : storage.showcasesForCatalog(catalogKey)) {
            ArmorStand stand = standByPlacement.get(ps.placementId());
            if (stand != null && stand.isValid()) {
                ItemStack helmet = NexoUtil.createItem(cat.nexoId());
                if (helmet != null) {
                    stand.getEquipment().setHelmet(helmet.clone());
                }
            }
        }
    }

    public void removeAllStandsForCatalog(String catalogKey) {
        for (PlacedShowcase ps : storage.showcasesForCatalog(catalogKey)) {
            removePlaced(ps.placementId(), false);
        }
    }
}
