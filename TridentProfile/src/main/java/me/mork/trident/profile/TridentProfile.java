package me.mork.trident.profile;

import me.mork.core.api.TridentCoreApi;
import me.mork.core.api.command.TridentCommandModule;
import me.mork.core.command.TridentCommandModuleRegistry;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;
import org.bukkit.ChatColor;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Profile and shared pack support for JNNGL vanilla-shaders:
 * <ul>
 *   <li><a href="https://github.com/JNNGL/vanilla-shaders/tree/main/fancy_player_models">Fancy Player Models</a>
 *       — 3D player head in menus via {@code PLAYER_HEAD} + item model / shaders (not map-based “bust” renders).</li>
 *   <li><a href="https://github.com/JNNGL/vanilla-shaders/tree/main/gui_avatars">GUI Avatars</a>
 *       — leaderboard avatar item models (bundled as assets only; same core translucent shader as Fancy).</li>
 * </ul>
 * The same files can be merged into a Nexo pack instead; this plugin optionally serves them over HTTP.
 */
public final class TridentProfile extends JavaPlugin implements Listener {

    /**
     * Bump when bundled shader/item assets change. Fancy shaders are shared; GUI Avatars adds item models only.
     */
    private static final String SHARED_PACK_KEY = "fancy-plus-gui-avatars-assets-r9";
    private static final String SHARED_PACK_FILE = "trident-profile-fancy-plus-gui-avatars-r9.zip";

    /** Stable UUID for {@link Player#addResourcePack(UUID, String, byte[], String, boolean)}; filter status events on this. */
    private static final UUID SHARED_RESOURCE_PACK_ID =
            UUID.nameUUIDFromBytes("tridentprofile-shared-fancy-pack".getBytes(StandardCharsets.UTF_8));

    private static final String[] BUNDLED_PACK_ENTRIES = {
            // 1.21.4+ item model graph (required for CMD → player_model; models/item/player_head alone is ignored)
            "profile_pack_base/assets/minecraft/items/player_head.json",
            // Fancy Player Models — legacy model files + shaders
            "profile_pack_base/assets/minecraft/models/item/player_head.json",
            "profile_pack_base/assets/minecraft/models/item/player_model.json",
            "profile_pack_base/assets/minecraft/shaders/core/rendertype_entity_translucent.json",
            "profile_pack_base/assets/minecraft/shaders/core/rendertype_entity_translucent.vsh",
            "profile_pack_base/assets/minecraft/shaders/core/rendertype_entity_translucent.fsh",
            // GUI Avatars — item models only (same translucent shader; leaderboards use minecraft:avatar / mirrored)
            "profile_pack_base/assets/minecraft/items/avatar.json",
            "profile_pack_base/assets/minecraft/items/avatar_mirrored.json",
            "profile_pack_base/assets/minecraft/models/item/avatar.json",
            "profile_pack_base/assets/minecraft/models/item/avatar_mirrored.json",
            "profile_pack_base/THIRD_PARTY_FANCY_PLAYER_MODELS.txt",
            "profile_pack_base/THIRD_PARTY_GUI_AVATARS.txt",
    };

    private final Map<UUID, CacheEntry> cache = new ConcurrentHashMap<>();
    private final Map<UUID, PackState> packStates = new ConcurrentHashMap<>();
    private final Object sharedPackLock = new Object();
    private HttpServer packServer;
    /** True only when {@link #setupPackServer()} bound HTTP and started listening. */
    private volatile boolean packHttpListening;
    private Path packsDir;
    private int skinWatcherTask = -1;
    private TridentCoreApi coreApi;
    private TridentCommandModule commandModule;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ensureConfigDefaults();
        warnIfPackUrlLikelyUnreachable();
        setupPackServer();
        Bukkit.getPluginManager().registerEvents(this, this);
        startSkinWatcher();
        registerCoreCommandModule();
        debug("Enabled");
    }

    @Override
    public void onDisable() {
        unregisterCoreCommandModule();
        if (skinWatcherTask != -1) {
            Bukkit.getScheduler().cancelTask(skinWatcherTask);
        }
        if (packServer != null) {
            packServer.stop(0);
            packServer = null;
        }
        packHttpListening = false;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String commandName = command.getName().toLowerCase();
        if ("profilereload".equals(commandName)) {
            return handleProfileDisplayReload(sender, args);
        }
        if ("tridentprofile".equals(commandName)) {
            return handleTridentProfileCommand(sender, args);
        }
        return false;
    }

    private boolean handleProfileDisplayReload(CommandSender sender, String[] args) {
        if (!sender.hasPermission("tridentprofile.reload")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }

        Player target;
        if (args.length >= 1) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found online: " + args[0]);
                return true;
            }
        } else {
            if (!(sender instanceof Player playerSender)) {
                sender.sendMessage(ChatColor.RED + "Usage: /profilereload <player>");
                return true;
            }
            target = playerSender;
        }

        reloadPlayerProfile(target);
        sender.sendMessage(ChatColor.GREEN + "Reloaded profile display for " + target.getName() + ".");
        if (!target.equals(sender)) {
            target.sendMessage(ChatColor.YELLOW + "Your profile display has been reloaded.");
        }
        return true;
    }

    private boolean handleTridentProfileCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sendProfileCommandHelp(sender);
            return true;
        }

        if (args.length >= 2
                && args[0].equalsIgnoreCase("profile")
                && args[1].equalsIgnoreCase("reload")) {
            return executeProfileConfigReload(sender);
        }
        if (args[0].equalsIgnoreCase("reload")) {
            return executeProfileConfigReload(sender);
        }

        sendProfileCommandHelp(sender);
        return true;
    }

    public boolean executeCoreProfileCommand(CommandSender sender, String[] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            return executeProfileConfigReload(sender);
        }
        sendProfileCommandHelp(sender);
        return true;
    }

    private boolean executeProfileConfigReload(CommandSender sender) {
        if (!sender.hasPermission("trident.profile.reload")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }
        reloadPluginRuntime();
        sender.sendMessage(ChatColor.GREEN + "TridentProfile config/runtime reloaded.");
        return true;
    }

    private void sendProfileCommandHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "TridentProfile commands:");
        sender.sendMessage(ChatColor.GRAY + "- /trident profile reload");
        sender.sendMessage(ChatColor.GRAY + "- /tridentprofile reload");
        sender.sendMessage(ChatColor.GRAY + "- /profilereload [player]");
    }

    private void reloadPluginRuntime() {
        reloadConfig();
        ensureConfigDefaults();
        warnIfPackUrlLikelyUnreachable();

        if (skinWatcherTask != -1) {
            Bukkit.getScheduler().cancelTask(skinWatcherTask);
            skinWatcherTask = -1;
        }
        startSkinWatcher();

        if (packServer != null) {
            packServer.stop(0);
            packServer = null;
        }
        packHttpListening = false;
        setupPackServer();

        cache.clear();
        packStates.clear();
    }

    /**
     * Called from TridentMenu by plugin-action reflection.
     */
    public void openProfileCard(Player player) {
        if (player == null) {
            return;
        }
        getProfileHeadItem(player);
        debug("openProfileCard called for " + player.getName());
    }

    /**
     * Fancy Player Models profile slot: vanilla {@link org.bukkit.Material#PLAYER_HEAD} with skin + custom model data
     * for the client pack (see class Javadoc).
     */
    public ItemStack getProfileHeadItem(Player player) {
        if (player == null) {
            return loadingItem();
        }
        UUID uuid = player.getUniqueId();
        CacheEntry cached = cache.get(uuid);
        if (isCacheFresh(cached) && cached != null) {
            return cached.item().clone();
        }

        ItemStack head = createProfileHeadItem(player);
        String sig = readSkinSignature(player);
        cache.put(uuid, new CacheEntry(head.clone(), sig, Instant.now()));
        return head;
    }

    /** Sends the merged Fancy + GUI Avatars client pack when {@code resource-pack.enabled} is true. */
    public void ensureProfileResourcePack(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        if (!getConfig().getBoolean("resource-pack.enabled", true)) {
            return;
        }
        if (!packHttpListening || packServer == null) {
            getLogger().warning("[TridentProfile] Resource pack HTTP server is not listening; "
                    + "clients cannot download the pack. Check bind address/port and that no other process uses the port.");
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            try {
                PreparedPack prepared = buildSharedPackOnce();
                if (prepared == null) {
                    return;
                }
                PackState state = packStates.get(player.getUniqueId());
                if (state != null
                        && state.packKey().equals(prepared.key())
                        && MessageDigest.isEqual(state.packSha1(), prepared.sha1())) {
                    debug("Skip pack send for " + player.getName() + " (same key+sha1 already applied).");
                    return;
                }
                packStates.put(player.getUniqueId(), new PackState(prepared.key(), prepared.sha1()));
                debug("Queue resource pack for " + player.getName() + " (" + prepared.fileName() + ")");
                String publicBase = getConfig().getString("resource-pack.public-url", "http://127.0.0.1:8930");
                String url = publicBase + "/packs/shared/" + prepared.fileName();
                Bukkit.getScheduler().runTask(this, () -> sendPack(player, prepared.id(), url, prepared.sha1()));
            } catch (Exception e) {
                getLogger().warning("[TridentProfile] Failed to prepare resource pack: " + e.getMessage());
            }
        });
    }

    private ItemStack createProfileHeadItem(Player player) {
        ItemStack head = new ItemStack(org.bukkit.Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(player);
            head.setItemMeta(meta);
        }
        int cmd = getConfig().getInt("resource-pack.fancy-player-model.custom-model-data", 1);
        applyFancyCustomModelDataComponent(head, cmd);
        return head;
    }

    /**
     * 1.21.4+ item models read {@code minecraft:custom_model_data} from the item <em>component</em> (float list).
     * {@link SkullMeta#setCustomModelData(int)} alone does not populate that for {@code range_dispatch} in
     * {@code assets/minecraft/items/player_head.json}.
     */
    private void applyFancyCustomModelDataComponent(ItemStack head, int cmd) {
        try {
            head.setData(
                    DataComponentTypes.CUSTOM_MODEL_DATA,
                    CustomModelData.customModelData().addFloat((float) cmd).build()
            );
        } catch (Throwable t) {
            if (head.getItemMeta() instanceof SkullMeta meta) {
                meta.setCustomModelData(cmd);
                head.setItemMeta(meta);
            }
        }
    }

    private ItemStack loadingItem() {
        ItemStack stack = new ItemStack(org.bukkit.Material.GRAY_STAINED_GLASS_PANE);
        var meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§7Loading profile...");
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private boolean isCacheFresh(CacheEntry entry) {
        if (entry == null) return false;
        long ttlMinutes = getConfig().getLong("cache-ttl-minutes", 30);
        return entry.fetchedAt().plusSeconds(ttlMinutes * 60).isAfter(Instant.now());
    }

    private void startSkinWatcher() {
        long interval = Math.max(20L, getConfig().getLong("skin-check-interval-seconds", 120) * 20L);
        debug("Starting skin watcher intervalTicks=" + interval);
        skinWatcherTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p == null || !p.isOnline()) {
                    continue;
                }
                UUID uuid = p.getUniqueId();
                CacheEntry entry = cache.get(uuid);
                if (entry == null) continue;

                String latest = readSkinSignature(p);
                if (!entry.skinSignature().equals(latest)) {
                    cache.remove(uuid);
                    debug("Skin signature changed for " + p.getName() + ", invalidating cache.");
                    getProfileHeadItem(p);
                }
            }
        }, interval, interval);
    }

    private String readSkinSignature(Player player) {
        try {
            PlayerProfile profile = player.getPlayerProfile();
            if (profile == null) return "unknown";
            PlayerTextures textures = profile.getTextures();
            if (textures == null || textures.getSkin() == null) return "unknown";
            return textures.getSkin().toExternalForm();
        } catch (Throwable t) {
            debug("Failed reading skin signature for " + player.getName() + ": " + t.getClass().getSimpleName());
            return "unknown";
        }
    }

    private void setupPackServer() {
        packHttpListening = false;
        if (!getConfig().getBoolean("resource-pack.enabled", true)) {
            return;
        }
        try {
            packsDir = getDataFolder().toPath().resolve("packs");
            Files.createDirectories(packsDir);
            String host = getConfig().getString("resource-pack.host", "0.0.0.0");
            int port = getConfig().getInt("resource-pack.port", 8930);
            packServer = HttpServer.create(new InetSocketAddress(host, port), 0);
            packServer.createContext("/packs", this::handlePackRequest);
            packServer.setExecutor(null);
            packServer.start();
            packHttpListening = true;
            getLogger().info("[TridentProfile] Resource-pack server started at " + host + ":" + port);
        } catch (Exception e) {
            getLogger().severe("[TridentProfile] Failed starting resource-pack server: " + e.getMessage());
            packServer = null;
            packHttpListening = false;
        }
    }

    private void handlePackRequest(HttpExchange exchange) {
        try {
            String path = exchange.getRequestURI().getPath();
            String[] parts = path.split("/");
            if (parts.length < 4) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            Path target;
            if ("shared".equalsIgnoreCase(parts[2])) {
                String file = parts[3];
                Path sharedRoot = packsDir.resolve("shared").normalize();
                target = sharedRoot.resolve(file).normalize();
                if (!target.startsWith(sharedRoot)) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
            } else {
                UUID uuid = UUID.fromString(parts[2]);
                String file = parts[3];
                Path userDir = packsDir.resolve(uuid.toString()).normalize();
                target = userDir.resolve(file).normalize();
                if (!target.startsWith(userDir)) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
            }
            if (!Files.exists(target)) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            byte[] bytes = Files.readAllBytes(target);
            exchange.getResponseHeaders().add("Content-Type", "application/zip");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        } catch (Exception e) {
            getLogger().warning("[TridentProfile] Pack HTTP request failed: " + e.getMessage());
            try {
                exchange.sendResponseHeaders(500, -1);
            } catch (Exception ignored) {
            }
        } finally {
            exchange.close();
        }
    }

    private static final String SHARED_PACK_VERSION_FILE = ".trident-shared-pack-key";

    private PreparedPack buildSharedPackOnce() throws Exception {
        if (packsDir == null) {
            return null;
        }
        synchronized (sharedPackLock) {
            Path sharedDir = packsDir.resolve("shared");
            Files.createDirectories(sharedDir);
            Path zipPath = sharedDir.resolve(SHARED_PACK_FILE);
            Path versionPath = sharedDir.resolve(SHARED_PACK_VERSION_FILE);

            String storedKey = "";
            if (Files.exists(versionPath)) {
                storedKey = Files.readString(versionPath, StandardCharsets.UTF_8).trim();
            }
            boolean zipMissingOrEmpty = !Files.exists(zipPath) || Files.size(zipPath) == 0L;
            boolean keyMismatch = !SHARED_PACK_KEY.equals(storedKey);
            if (zipMissingOrEmpty || keyMismatch) {
                if (Files.exists(zipPath)) {
                    Files.delete(zipPath);
                }
                try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
                    writeZip(zos, "pack.mcmeta", packMcmeta());
                    writeBundledPackFiles(zos);
                    writeZip(zos, "assets/nexo/items/profile_picture_body_dynamic.json", nexoProfilePictureItemJson());
                }
                Files.writeString(versionPath, SHARED_PACK_KEY, StandardCharsets.UTF_8);
            }

            byte[] zip = Files.readAllBytes(zipPath);
            byte[] sha1 = sha1(zip);
            return new PreparedPack(SHARED_RESOURCE_PACK_ID, SHARED_PACK_KEY, SHARED_PACK_FILE, sha1);
        }
    }

    private void writeBundledPackFiles(ZipOutputStream zos) throws Exception {
        for (String resourcePath : BUNDLED_PACK_ENTRIES) {
            try (InputStream in = openBundledPackStream(resourcePath)) {
                if (in == null) {
                    throw new IllegalStateException("Missing classpath resource: " + resourcePath);
                }
                byte[] bytes = in.readAllBytes();
                String zipPath = resourcePath.substring("profile_pack_base/".length());
                writeZipBytes(zos, zipPath, bytes);
            }
        }
    }

    private InputStream openBundledPackStream(String path) {
        return getClass().getClassLoader().getResourceAsStream(path);
    }

    private void sendPack(Player player, UUID id, String url, byte[] sha1) {
        if (!player.isOnline()) return;
        String promptRaw = getConfig().getString("resource-pack.prompt", "&7Loading profile resources...");
        String prompt = ChatColor.translateAlternateColorCodes('&', promptRaw);
        boolean required = getConfig().getBoolean("resource-pack.required", false);
        /*
         * Pop our pack first so a new SHA-1 is not ignored by clients that still hold the old bytes for this UUID.
         * (Nexo and other plugins use different pack UUIDs.)
         */
        try {
            player.removeResourcePack(id);
        } catch (Throwable ignored) {
        }
        try {
            player.addResourcePack(id, url, sha1, prompt, required);
        } catch (Throwable ignored) {
            player.setResourcePack(url, sha1, prompt, required);
        }
    }

    private String packMcmeta() {
        return """
                {
                  "pack": {
                    "pack_format": 46,
                    "supported_formats": {
                      "min_inclusive": 34,
                      "max_inclusive": 99
                    },
                    "description": "TridentProfile: Fancy Player Models + GUI Avatars assets (JNNGL vanilla-shaders)"
                  }
                }
                """;
    }

    /**
     * Item model override for Nexo {@code profile_picture_body_dynamic}: use vanilla player head model
     * so bundled {@code assets/minecraft/models/item/player_head.json} (CMD → player_model) applies.
     */
    private String nexoProfilePictureItemJson() {
        return """
                {
                  "oversized_in_gui": true,
                  "model": {
                    "type": "minecraft:model",
                    "model": "minecraft:item/player_head"
                  }
                }
                """;
    }

    private void writeZip(ZipOutputStream zos, String path, String content) throws Exception {
        writeZipBytes(zos, path, content.getBytes(StandardCharsets.UTF_8));
    }

    private void writeZipBytes(ZipOutputStream zos, String path, byte[] bytes) throws Exception {
        ZipEntry entry = new ZipEntry(path);
        zos.putNextEntry(entry);
        zos.write(bytes);
        zos.closeEntry();
    }

    private byte[] sha1(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        return digest.digest(data);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        packStates.remove(player.getUniqueId());
        /*
         * Defer the pack so Nexo (and other plugins) can apply their resource packs first.
         * Later packs override overlapping paths, so ours must load after Nexo for
         * assets/nexo/items/profile_picture_body_dynamic.json to win.
         */
        long skinTicks = Math.max(20L, getConfig().getLong("skin-apply-delay-seconds", 3) * 20L);
        long joinPackTicks = Math.max(20L, getConfig().getLong("resource-pack.join-delay-ticks", 100));
        long firstPackAt = Math.max(skinTicks, joinPackTicks);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!player.isOnline()) {
                return;
            }
            ensureProfileResourcePack(player);
        }, firstPackAt);

        long restack = getConfig().getLong("resource-pack.restack-delay-after-first-ticks", 80);
        if (restack > 0L) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (!player.isOnline()) {
                    return;
                }
                packStates.remove(player.getUniqueId());
                ensureProfileResourcePack(player);
            }, firstPackAt + restack);
        }

        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!player.isOnline()) {
                return;
            }
            reloadPlayerProfile(player);
        }, delayedTicksForSkinReload(firstPackAt, restack));
    }

    /**
     * Run skin reload after the first (and optional restack) pack sends so the client has assets
     * before we invalidate menu cache.
     */
    private long delayedTicksForSkinReload(long firstPackAt, long restack) {
        long base = Math.max(20L, getConfig().getLong("skin-apply-delay-seconds", 3) * 20L);
        long afterPacks = restack > 0L ? firstPackAt + restack : firstPackAt;
        return Math.max(base, afterPacks + 20L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        packStates.remove(uuid);
    }

    @EventHandler
    public void onPackStatus(PlayerResourcePackStatusEvent event) {
        if (!SHARED_RESOURCE_PACK_ID.equals(event.getID())) {
            return;
        }
        PlayerResourcePackStatusEvent.Status status = event.getStatus();
        String name = event.getPlayer().getName();
        debug("TridentProfile pack status for " + name + ": " + status);
        switch (status) {
            case SUCCESSFULLY_LOADED -> getLogger().info("[TridentProfile] Fancy+GUI-Avatars pack loaded for " + name);
            case DECLINED -> getLogger().warning("[TridentProfile] " + name + " declined the TridentProfile pack; "
                    + "Fancy profile / GUI avatars will not apply until they accept it.");
            case FAILED_DOWNLOAD -> getLogger().warning("[TridentProfile] " + name + " failed to download the TridentProfile pack. "
                    + "Set resource-pack.public-url to an address clients can reach (not 127.0.0.1 for remote players).");
            case INVALID_URL -> getLogger().warning("[TridentProfile] " + name + " invalid TridentProfile pack URL (check public-url).");
            case DISCARDED -> getLogger().fine("[TridentProfile] " + name + " discarded the TridentProfile pack.");
            case ACCEPTED -> getLogger().fine("[TridentProfile] " + name + " accepted the TridentProfile pack.");
            case DOWNLOADED -> getLogger().fine("[TridentProfile] " + name + " finished downloading the TridentProfile pack.");
            default -> getLogger().info("[TridentProfile] TridentProfile pack status for " + name + ": " + status);
        }
    }

    private void reloadPlayerProfile(Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        cache.remove(uuid);
        packStates.remove(uuid);
        ensureProfileResourcePack(player);
    }

    private void registerCoreCommandModule() {
        coreApi = loadCoreApi();
        if (coreApi == null) {
            return;
        }
        TridentCommandModuleRegistry commandRegistry = coreApi.services().get(TridentCommandModuleRegistry.class);
        if (commandRegistry == null) {
            return;
        }
        commandModule = new TridentProfileCommandModule(this);
        commandRegistry.register(commandModule);
    }

    private void unregisterCoreCommandModule() {
        if (commandModule == null || coreApi == null) {
            return;
        }
        TridentCommandModuleRegistry commandRegistry = coreApi.services().get(TridentCommandModuleRegistry.class);
        if (commandRegistry != null) {
            commandRegistry.unregister(commandModule);
        }
        commandModule = null;
        coreApi = null;
    }

    private TridentCoreApi loadCoreApi() {
        RegisteredServiceProvider<TridentCoreApi> provider =
                Bukkit.getServicesManager().getRegistration(TridentCoreApi.class);
        return provider != null ? provider.getProvider() : null;
    }

    private static final class TridentProfileCommandModule implements TridentCommandModule {
        private final TridentProfile plugin;

        private TridentProfileCommandModule(TridentProfile plugin) {
            this.plugin = plugin;
        }

        @Override
        public String name() {
            return "profile";
        }

        @Override
        public boolean execute(CommandSender sender, String[] args) {
            return plugin.executeCoreProfileCommand(sender, args);
        }

        @Override
        public java.util.List<String> tabComplete(CommandSender sender, String[] args) {
            if (args.length <= 1) {
                return java.util.List.of("reload");
            }
            return java.util.List.of();
        }

        @Override
        public java.util.List<String> helpLines() {
            return java.util.List.of("/trident profile reload");
        }

        @Override
        public String permission() {
            return "trident.profile.reload";
        }
    }

    private record CacheEntry(ItemStack item, String skinSignature, Instant fetchedAt) {}
    /** Last pack identity sent to the client; SHA must match or we re-send after zip rebuilds. */
    private record PackState(String packKey, byte[] packSha1) {}
    private record PreparedPack(UUID id, String key, String fileName, byte[] sha1) {}

    private void debug(String message) {
        if (!getConfig().getBoolean("debug", false)) {
            return;
        }
        getLogger().info("[TridentProfile][Debug] " + message);
    }

    private void warnIfPackUrlLikelyUnreachable() {
        if (!getConfig().getBoolean("resource-pack.enabled", true)) {
            return;
        }
        String url = getConfig().getString("resource-pack.public-url", "");
        if (url == null) {
            return;
        }
        String lower = url.toLowerCase();
        if (lower.contains("127.0.0.1") || lower.contains("localhost")) {
            getLogger().warning("[TridentProfile] resource-pack.public-url points to localhost. "
                    + "Remote players cannot download the pack from their own machine; use your server's public IP or hostname.");
        }
    }

    private void ensureConfigDefaults() {
        boolean changed = false;
        if (!getConfig().contains("debug")) {
            getConfig().set("debug", false);
            changed = true;
        }
        if (!getConfig().contains("skin-apply-delay-seconds")) {
            getConfig().set("skin-apply-delay-seconds", 3);
            changed = true;
        }
        if (!getConfig().contains("resource-pack.enabled")) {
            getConfig().set("resource-pack.enabled", true);
            changed = true;
        }
        if (!getConfig().contains("resource-pack.host")) {
            getConfig().set("resource-pack.host", "0.0.0.0");
            changed = true;
        }
        if (!getConfig().contains("resource-pack.port")) {
            getConfig().set("resource-pack.port", 8930);
            changed = true;
        }
        if (!getConfig().contains("resource-pack.public-url")) {
            getConfig().set("resource-pack.public-url", "http://127.0.0.1:8930");
            changed = true;
        }
        if (!getConfig().contains("resource-pack.required")) {
            getConfig().set("resource-pack.required", false);
            changed = true;
        }
        if (!getConfig().contains("resource-pack.prompt")) {
            getConfig().set("resource-pack.prompt", "&7Loading profile resources...");
            changed = true;
        }
        if (!getConfig().contains("resource-pack.fancy-player-model.custom-model-data")) {
            getConfig().set("resource-pack.fancy-player-model.custom-model-data", 1);
            changed = true;
        }
        if (!getConfig().contains("cache-ttl-minutes")) {
            getConfig().set("cache-ttl-minutes", 30);
            changed = true;
        }
        if (!getConfig().contains("skin-check-interval-seconds")) {
            getConfig().set("skin-check-interval-seconds", 120);
            changed = true;
        }
        if (!getConfig().contains("resource-pack.join-delay-ticks")) {
            getConfig().set("resource-pack.join-delay-ticks", 100);
            changed = true;
        }
        if (!getConfig().contains("resource-pack.restack-delay-after-first-ticks")) {
            getConfig().set("resource-pack.restack-delay-after-first-ticks", 80);
            changed = true;
        }
        if (changed) {
            saveConfig();
            getLogger().info("[TridentProfile] Added missing config defaults.");
        }
    }
}
