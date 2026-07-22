package com.trident.lands.service;

import com.trident.lands.api.ClaimService;
import com.trident.lands.claim.ChunkClaimCache;
import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimType;
import com.trident.lands.claim.event.ClaimCreateEvent;
import com.trident.lands.claim.event.ClaimDeleteEvent;
import com.trident.lands.config.LandsConfig;
import com.trident.lands.storage.claim.ClaimRepository;
import com.trident.lands.util.ChunkKey;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

public final class ClaimManager implements ClaimService {

    private final ClaimRepository claimRepository;
    private final PermissionService permissionService;
    private final EconomyService economyService;
    private final JavaPlugin plugin;
    private final ChunkClaimCache chunkCache;
    private final Map<UUID, List<Claim>> claimsByOwner;
    private final Map<UUID, Claim> claimsById;
    private final Map<String, Integer> chunksByWorld;
    private volatile LandAllianceService allianceService;
    private volatile ClaimPowerService powerService;
    private volatile LandEventService eventService;
    private final AtomicLong lookupCount = new AtomicLong();
    private final AtomicLong lookupNanos = new AtomicLong();
    private volatile LandsConfig config;

    public ClaimManager(
            ClaimRepository claimRepository,
            PermissionService permissionService,
            EconomyService economyService,
            LandsConfig config,
            JavaPlugin plugin
    ) {
        this.claimRepository = claimRepository;
        this.permissionService = permissionService;
        this.economyService = economyService;
        this.config = config;
        this.plugin = plugin;
        this.chunkCache = new ChunkClaimCache();
        this.claimsByOwner = new ConcurrentHashMap<>();
        this.claimsById = new ConcurrentHashMap<>();
        this.chunksByWorld = new ConcurrentHashMap<>();
    }

    public CompletableFuture<Void> initialize() {
        return claimRepository.initialize()
                .thenCompose(ignored -> claimRepository.loadAllClaims())
                .thenAccept(claims -> claims.forEach(this::indexClaim));
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public void bindAllianceService(LandAllianceService allianceService) {
        this.allianceService = allianceService;
    }

    public void bindPowerService(ClaimPowerService powerService) {
        this.powerService = powerService;
    }

    public void bindEventService(LandEventService eventService) {
        this.eventService = eventService;
    }

    @Override
    public CompletableFuture<Claim> createClaim(Player player, Chunk chunk) {
        return createClaim(player, chunk, ClaimType.PLAYER);
    }

    public CompletableFuture<Claim> createClaim(Player player, Chunk chunk, ClaimType claimType) {
        if (!config.worlds().isWorldEnabled(chunk.getWorld().getName())) {
            return CompletableFuture.failedFuture(new IllegalStateException("Claiming is disabled in this world."));
        }
        ChunkKey key = ChunkKey.from(chunk);
        if (chunkCache.get(key).isPresent()) {
            return CompletableFuture.failedFuture(new IllegalStateException("Chunk is already claimed."));
        }

        int maxChunks = permissionService.resolveChunkLimit(player, config.claims().maxChunksPerPlayer());
        if (eventService != null) {
            double multiplier = eventService.multiplier("double-claim");
            maxChunks = (int) Math.max(1, Math.floor(maxChunks * multiplier));
        }
        int maxClaims = permissionService.resolveClaimLimit(player, config.claims().maxClaimsPerPlayer());
        List<Claim> current = claimsByOwner.getOrDefault(player.getUniqueId(), List.of());
        if (current.size() >= maxClaims) {
            return CompletableFuture.failedFuture(new IllegalStateException("You reached your max claims limit."));
        }
        if (current.size() >= maxChunks) {
            return CompletableFuture.failedFuture(new IllegalStateException("You reached your max chunk limit."));
        }
        int worldClaims = chunksByWorld.getOrDefault(chunk.getWorld().getName(), 0);
        if (worldClaims >= config.claims().maxChunksPerWorld()) {
            return CompletableFuture.failedFuture(new IllegalStateException("This world reached max claimed chunks."));
        }
        double claimCost = config.economy().claimCost();
        if (eventService != null) {
            claimCost = claimCost * eventService.multiplier("free-claim-day");
        }
        if (!economyService.charge(player, claimCost)) {
            return CompletableFuture.failedFuture(new IllegalStateException("Not enough money to claim."));
        }

        Claim claim = Claim.fromChunk(UUID.randomUUID(), player.getUniqueId(), chunk, claimType);
        indexClaim(claim);
        return claimRepository.insert(claim)
                .thenApply(ignored -> {
                    Bukkit.getScheduler().runTask(plugin,
                            () -> Bukkit.getPluginManager().callEvent(new ClaimCreateEvent(player, claim)));
                    return claim;
                })
                .exceptionallyCompose(ex -> {
                    removeLocal(key);
                    return CompletableFuture.failedFuture(ex);
                });
    }

    public CompletableFuture<Boolean> removeClaim(Player actor, Chunk chunk) {
        ChunkKey key = ChunkKey.from(chunk);
        Claim removed = removeLocal(key);
        if (removed == null) {
            return CompletableFuture.completedFuture(false);
        }
        return claimRepository.deleteByChunk(key.world(), key.x(), key.z())
                .thenApply(done -> {
                    Bukkit.getScheduler().runTask(plugin,
                            () -> Bukkit.getPluginManager().callEvent(new ClaimDeleteEvent(actor, removed)));
                    return done;
                })
                .exceptionally(ex -> false);
    }

    @Override
    public CompletableFuture<Boolean> removeClaim(Chunk chunk) {
        ChunkKey key = ChunkKey.from(chunk);
        Claim removed = removeLocal(key);
        if (removed == null) {
            return CompletableFuture.completedFuture(false);
        }
        return claimRepository.deleteByChunk(key.world(), key.x(), key.z())
                .exceptionally(ex -> false);
    }

    @Override
    public Optional<Claim> getClaimAt(Location location) {
        long start = System.nanoTime();
        if (location.getWorld() == null || !config.worlds().isWorldEnabled(location.getWorld().getName())) {
            lookupCount.incrementAndGet();
            lookupNanos.addAndGet(System.nanoTime() - start);
            return Optional.empty();
        }
        Optional<Claim> claim = chunkCache.get(location);
        lookupCount.incrementAndGet();
        lookupNanos.addAndGet(System.nanoTime() - start);
        return claim;
    }

    @Override
    public List<Claim> getClaimsOfPlayer(UUID ownerUuid) {
        return new ArrayList<>(claimsByOwner.getOrDefault(ownerUuid, List.of()));
    }

    public boolean canBuild(UUID player, Claim claim) {
        if (powerService != null && powerService.isVulnerable(claim)) {
            return true;
        }
        if (claim.ownerUUID().equals(player)) {
            return true;
        }
        com.trident.lands.claim.TrustRole role = claim.trusts().get(player);
        if (role == com.trident.lands.claim.TrustRole.ADMIN || role == com.trident.lands.claim.TrustRole.BUILDER) {
            return true;
        }
        if (allianceService == null) {
            return false;
        }
        for (Claim owned : getClaimsOfPlayer(player)) {
            if (allianceService.areAllied(owned, claim)) {
                return true;
            }
        }
        return false;
    }

    public boolean canAccess(UUID player, Claim claim) {
        if (powerService != null && powerService.isVulnerable(claim)) {
            return true;
        }
        if (claim.ownerUUID().equals(player)) {
            return true;
        }
        if (claim.trusts().containsKey(player)) {
            return true;
        }
        if (allianceService == null) {
            return false;
        }
        for (Claim owned : getClaimsOfPlayer(player)) {
            if (allianceService.areAllied(owned, claim)) {
                return true;
            }
        }
        return false;
    }

    public int totalClaims() {
        return chunkCache.size();
    }

    public long averageLookupNanos() {
        long count = lookupCount.get();
        return count == 0 ? 0L : lookupNanos.get() / count;
    }

    public List<Claim> allClaims() {
        return claimsByOwner.values().stream().flatMap(List::stream).toList();
    }

    public Claim getClaimById(UUID claimId) {
        return claimsById.get(claimId);
    }

    public CompletableFuture<Void> updateMeta(Claim claim) {
        return claimRepository.updateMeta(claim);
    }

    public CompletableFuture<Void> updateStatus(Claim claim) {
        return claimRepository.updateStatus(claim);
    }

    public CompletableFuture<Void> transferOwnership(Claim claim, UUID newOwner) {
        List<Claim> oldOwnerClaims = claimsByOwner.get(claim.ownerUUID());
        if (oldOwnerClaims != null) {
            oldOwnerClaims.removeIf(c -> c.claimId().equals(claim.claimId()));
        }
        Claim transferred = new Claim(
                claim.claimId(),
                newOwner,
                claim.world(),
                claim.chunkX(),
                claim.chunkZ(),
                claim.creationTime(),
                claim.claimType(),
                claim.name(),
                claim.icon(),
                claim.upgradeTier(),
                claim.status(),
                claim.unpaidSinceEpochMillis()
        );
        transferred.trusts().putAll(claim.trusts());
        transferred.flags().putAll(claim.flags());
        chunkCache.put(transferred);
        claimsById.put(transferred.claimId(), transferred);
        claimsByOwner.computeIfAbsent(newOwner, ignored -> new CopyOnWriteArrayList<>()).add(transferred);
        return claimRepository.deleteByChunk(claim.world(), claim.chunkX(), claim.chunkZ())
                .thenCompose(ignored -> claimRepository.insert(transferred))
                .thenCompose(ignored -> claimRepository.replaceTrusts(transferred));
    }

    public CompletableFuture<Void> trust(Claim claim, UUID target, com.trident.lands.claim.TrustRole role) {
        claim.trusts().put(target, role);
        return claimRepository.replaceTrusts(claim);
    }

    public CompletableFuture<Void> untrust(Claim claim, UUID target) {
        claim.trusts().remove(target);
        return claimRepository.replaceTrusts(claim);
    }

    private void indexClaim(Claim claim) {
        chunkCache.put(claim);
        claimsById.put(claim.claimId(), claim);
        claimsByOwner.computeIfAbsent(claim.ownerUUID(), ignored -> new CopyOnWriteArrayList<>()).add(claim);
        chunksByWorld.merge(claim.world(), 1, Integer::sum);
    }

    private Claim removeLocal(ChunkKey key) {
        Claim removed = chunkCache.remove(key);
        if (removed != null) {
            List<Claim> claims = claimsByOwner.get(removed.ownerUUID());
            if (claims != null) {
                claims.removeIf(claim -> claim.claimId().equals(removed.claimId()));
            }
            claimsById.remove(removed.claimId());
            chunksByWorld.computeIfPresent(removed.world(), (ignored, count) -> Math.max(0, count - 1));
        }
        return removed;
    }
}
