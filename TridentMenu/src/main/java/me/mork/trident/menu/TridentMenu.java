package me.mork.trident.menu;

import me.mork.core.api.TridentCoreApi;
import me.mork.trident.menu.action.MenuActionExecutor;
import me.mork.trident.menu.command.TridentMenuCommand;
import me.mork.trident.menu.config.MenuConfigLoader;
import me.mork.trident.menu.config.MenuDefinition;
import me.mork.trident.menu.cosmetics.CosmeticsStonecutterListener;
import me.mork.trident.menu.cosmetics.CosmeticsWrapService;
import me.mork.trident.menu.gui.MenuListener;
import me.mork.trident.menu.gui.MenuSession;
import me.mork.trident.menu.integration.protocol.AdvancementInterceptListener;
import me.mork.trident.menu.nexo.NexoIconResolver;
import me.mork.trident.menu.registry.ActionRegistry;
import me.mork.trident.menu.registry.MenuRegistry;
import me.mork.core.command.TridentCommandModuleRegistry;
import me.mork.core.hooks.TridentRanksHook;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TridentMenu extends JavaPlugin {

    private static TridentMenu instance;

    /**
     * Last time the player opened or navigated a Trident menu. Used to avoid a race where
     * {@link AdvancementInterceptListener} runs while the inventory is briefly closed during
     * {@code openInventory} and incorrectly reopens profile_main.
     */
    private final Map<UUID, Long> tridentMenuActivityMs = new ConcurrentHashMap<>();

    private MenuRegistry menuRegistry;
    private ActionRegistry actionRegistry;
    private MenuActionExecutor actionExecutor;
    private TridentCoreApi coreApi;

    private NexoIconResolver iconResolver;
    private TridentMenuCommand commandModule;
    private CosmeticsWrapService cosmeticsWraps;

    /* ---------------------------------------------------------------------- */
    /* Lifecycle                                                              */
    /* ---------------------------------------------------------------------- */

    @Override
    public void onEnable() {
        instance = this;

        coreApi = loadCoreApi();
        if (coreApi == null) {
            getLogger().severe(
                    "[TridentMenu] TridentCoreApi not found. Disabling plugin."
            );
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        this.menuRegistry = new MenuRegistry();
        this.actionRegistry = new ActionRegistry();
        this.actionExecutor = new MenuActionExecutor(actionRegistry);
        this.cosmeticsWraps = new CosmeticsWrapService(this);

        saveDefaultConfig();

        File menusDir = new File(getDataFolder(), "menus");
        if (!menusDir.exists()) {
            menusDir.mkdirs();
        }
        File profileMenuFile = new File(menusDir, "profile.yml");
        if (!profileMenuFile.exists()) {
            saveResource("menus/profile.yml", false);
            getLogger().info("[TridentMenu] Installed default menus/profile.yml (none existed).");
        }

        new MenuConfigLoader(this, menuRegistry).loadAll();
        cosmeticsWraps.initialize();

        // Initial service scan (safe even if null)
        refreshServices();

        // Commands
        TridentCommandModuleRegistry commandRegistry =
                coreApi.services().get(TridentCommandModuleRegistry.class);
        if (commandRegistry != null) {
            commandModule = new TridentMenuCommand(this);
            commandRegistry.register(commandModule);
        } else {
            getLogger().warning("[TridentMenu] Command registry not available; module not registered.");
        }

        // Listeners
        Bukkit.getPluginManager().registerEvents(
                new MenuListener(),
                this
        );
        Bukkit.getPluginManager().registerEvents(
                new me.mork.trident.menu.listener.MenuServiceListener(),
                this
        );
        Bukkit.getPluginManager().registerEvents(
                new CosmeticsStonecutterListener(),
                this
        );

        // ProtocolLib integration
        Plugin protocolLib = Bukkit.getPluginManager().getPlugin("ProtocolLib");
        if (protocolLib != null && protocolLib.isEnabled()) {
            new AdvancementInterceptListener(this).register();
            getLogger().info("[TridentMenu] ProtocolLib detected.");
        }

        // Delay Nexo resolver by 1 tick
        Bukkit.getScheduler().runTask(this, () -> {
            this.iconResolver = new NexoIconResolver(this);
            getLogger().info("[TridentMenu] NexoIconResolver initialized.");
        });

        getLogger().info("TridentMenu enabled.");
    }

    @Override
    public void onDisable() {
        if (commandModule != null && coreApi != null) {
            TridentCommandModuleRegistry commandRegistry =
                    coreApi.services().get(TridentCommandModuleRegistry.class);
            if (commandRegistry != null) {
                commandRegistry.unregister(commandModule);
            }
        }
        if (cosmeticsWraps != null) {
            cosmeticsWraps.shutdown();
        }
        getLogger().info("TridentMenu disabled.");
    }

    /* ---------------------------------------------------------------------- */
    /* Service handling                                                       */
    /* ---------------------------------------------------------------------- */

    /**
     * Re-scan Bukkit services.
     * Called after TridentBackpack / TridentRanks enable.
     */
    public void refreshServices() {

        Object backpackDetected =
                loadService("me.mork.backpack.api.BackpackService");

        if (backpackDetected != null) {
            getLogger().info("[TridentMenu] BackpackService detected.");
        } else {
            getLogger().warning("[TridentMenu] BackpackService not found.");
        }

        Plugin ranksPlugin = Bukkit.getPluginManager().getPlugin("TridentRanks");
        if (ranksPlugin != null && ranksPlugin.isEnabled()) {
            getLogger().info("[TridentMenu] TridentRanks plugin detected.");
        } else if (ranksPlugin != null) {
            getLogger().warning("[TridentMenu] TridentRanks plugin is present but disabled.");
        } else {
            getLogger().warning("[TridentMenu] TridentRanks plugin not found.");
        }

        registerExternalActions();
    }

    private Object loadService(String className) {
        try {
            Class<?> clazz = Class.forName(className);
            RegisteredServiceProvider<?> provider =
                    Bukkit.getServicesManager().getRegistration(clazz);
            return provider != null ? provider.getProvider() : null;
        } catch (ClassNotFoundException ignored) {
            return null;
        }
    }

    private TridentCoreApi loadCoreApi() {
        RegisteredServiceProvider<TridentCoreApi> provider =
                Bukkit.getServicesManager().getRegistration(TridentCoreApi.class);
        return provider != null ? provider.getProvider() : null;
    }

    /* ---------------------------------------------------------------------- */
    /* External action registration                                           */
    /* ---------------------------------------------------------------------- */
    private void registerExternalActions() {

        // Prevent duplicate registration
        actionRegistry.clearExternal();

        // 🔑 Backpack action — RESOLVED AT CLICK TIME
        actionRegistry.register(
                "TridentBackpack",
                "openBackpack",
                player -> invokeDynamic(
                        "me.mork.backpack.api.BackpackService",
                        "openBackpack",
                        player
                )
        );

        // Rank action (resolved dynamically at click time)
        if (ranks()) {
            actionRegistry.register(
                    "TridentRanks",
                    "openRanks",
                    this::openRanksViewer
            );
        }
    }

    public void openRanksViewer(Player player) {
        if (player == null) {
            return;
        }

        if (TridentRanksHook.openRanks(player)) {
            return;
        }

        player.sendMessage("§cRanks is unavailable right now.");
        getLogger().warning("[TridentMenu] Unable to open ranks for " + player.getName() + "; TridentRanks hook unavailable.");
    }

    /* ---------------------------------------------------------------------- */
    /* Invocation helpers                                                     */
    /* ---------------------------------------------------------------------- */

    private void invokeDynamic(
            String serviceClass,
            String method,
            Player player
    ) {
        Object service = loadService(serviceClass);
        if (service == null) {
            getLogger().warning(
                    "[TridentMenu] Service unavailable: " + serviceClass
            );
            return;
        }

        invoke(service, method, player);
    }

    private void invoke(Object service, String method, Player player) {
        try {
            service.getClass()
                    .getMethod(method, Player.class)
                    .invoke(service, player);
        } catch (Throwable t) {
            getLogger().warning(
                    "[TridentMenu] Failed invoking " + method +
                            " for " + player.getName()
            );
            getLogger().info(
                    "[DEBUG] Menu action invoked → " +
                            service.getClass().getName() +
                            "." + method +
                            " for " + player.getName()
            );

            // 🔥 PROOF TEST — DO NOT REMOVE
            t.printStackTrace();
        }
    }


    /* ---------------------------------------------------------------------- */
    /* Menu opening                                                           */
    /* ---------------------------------------------------------------------- */

    public void openMenu(Player player, String menuId, String startPage) {
        if (iconResolver == null) {
            player.sendMessage("§cMenu is still initializing. Please try again.");
            return;
        }

        MenuDefinition menu = menuRegistry.get(menuId);
        if (menu == null) {
            player.sendMessage("§cMenu not found: " + menuId);
            return;
        }

        String page =
                startPage != null
                        ? startPage
                        : menu.pages().keySet().iterator().next();

        noteTridentMenuActivity(player);

        new MenuSession(
                player,
                menu,
                page,
                actionExecutor,
                iconResolver,
                this
        ).open();
    }

    public void openCosmeticsHub(Player player) {
        if (cosmeticsWraps == null) {
            player.sendMessage("§cCosmetics hub is unavailable right now.");
            return;
        }
        cosmeticsWraps.openStonecutter(player);
    }

    /* ---------------------------------------------------------------------- */
    /* Accessors                                                              */
    /* ---------------------------------------------------------------------- */

    public static TridentMenu get() {
        return instance;
    }

    public ActionRegistry actions() {
        return actionRegistry;
    }

    public MenuRegistry menus() {
        return menuRegistry;
    }

    public NexoIconResolver iconResolver() {
        return iconResolver;
    }

    public TridentCoreApi coreApi() {
        return coreApi;
    }

    public CosmeticsWrapService cosmeticsWraps() {
        return cosmeticsWraps;
    }

    public void noteTridentMenuActivity(Player player) {
        if (player != null) {
            tridentMenuActivityMs.put(player.getUniqueId(), System.currentTimeMillis());
        }
    }

    /**
     * @param windowMs e.g. 500 to cover a tab-switch tick where the top inventory has no holder yet
     */
    public boolean hadTridentMenuActivityRecently(Player player, long windowMs) {
        if (player == null) {
            return false;
        }
        Long t = tridentMenuActivityMs.get(player.getUniqueId());
        return t != null && System.currentTimeMillis() - t < windowMs;
    }

    /** When {@code config.yml} {@code debug-menu} is true, logs one line (for tab / inventory issues). */
    public void menuDebug(String line) {
        if (!getConfig().getBoolean("debug-menu", false)) {
            return;
        }
        getLogger().info("[MenuDebug] " + line);
    }

    public void menuDebug(Player player, String line) {
        if (!getConfig().getBoolean("debug-menu", false)) {
            return;
        }
        getLogger().info("[MenuDebug] " + player.getName() + " | " + line);
    }

    /* ---------------------------------------------------------------------- */
    /* Public service accessors (dynamic, safe)                                */
    /* ---------------------------------------------------------------------- */

    /**
     * @return BackpackService instance if available, otherwise null
     */
    public Object backpack() {
        return loadService("me.mork.backpack.api.BackpackService");
    }

    /**
     * @return true if TridentRanks plugin is loaded and enabled
     */
    public boolean ranks() {
        Plugin ranksPlugin = Bukkit.getPluginManager().getPlugin("TridentRanks");
        return ranksPlugin != null && ranksPlugin.isEnabled();
    }

    /**
     * Fancy Player Models profile slot item from TridentProfile ({@code PLAYER_HEAD} + pack CMD), or null if unavailable.
     */
    public ItemStack profileHeadItem(Player player) {
        if (player == null) {
            return null;
        }
        Plugin profile = Bukkit.getPluginManager().getPlugin("TridentProfile");
        if (profile == null || !profile.isEnabled()) {
            getLogger().warning("[TridentMenu] TridentProfile is not enabled; using fallback icon for profile picture.");
            return null;
        }
        try {
            Object result = profile.getClass()
                    .getMethod("getProfileHeadItem", Player.class)
                    .invoke(profile, player);
            return result instanceof ItemStack item ? item : null;
        } catch (Throwable t) {
            getLogger().warning("[TridentMenu] Failed to fetch profile head from TridentProfile: " + t.getClass().getSimpleName());
            return null;
        }
    }

    /** TridentProfile merged pack (Fancy Player Models + GUI Avatars assets) when HTTP pack delivery is enabled. */
    public void ensureProfileResourcePack(Player player) {
        if (player == null) {
            return;
        }
        Plugin profile = Bukkit.getPluginManager().getPlugin("TridentProfile");
        if (profile == null || !profile.isEnabled()) {
            return;
        }
        try {
            profile.getClass()
                    .getMethod("ensureProfileResourcePack", Player.class)
                    .invoke(profile, player);
        } catch (Throwable ignored) {
        }
    }

}
