package me.mork.trident.menu.gui;

import me.mork.trident.menu.action.MenuActionExecutor;
import me.mork.trident.menu.config.MenuDefinition;
import me.mork.trident.menu.config.MenuItemDefinition;
import me.mork.trident.menu.config.MenuPageDefinition;
import me.mork.trident.menu.config.MenuTabDefinition;
import me.mork.trident.menu.nexo.NexoIconResolver;
import me.mork.trident.menu.TridentMenu;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public final class MenuSession {

    private final Player player;
    private final MenuDefinition menu;
    private final MenuActionExecutor executor;
    private final NexoIconResolver iconResolver;
    private final TridentMenu plugin;

    private String currentPage;
    private Inventory inventory;

    public MenuSession(
            Player player,
            MenuDefinition menu,
            String startPage,
            MenuActionExecutor executor,
            NexoIconResolver iconResolver,
            TridentMenu plugin
    ) {
        this.player = player;
        this.menu = menu;
        this.currentPage = startPage;
        this.executor = executor;
        this.iconResolver = iconResolver;
        this.plugin = plugin;
    }

    /* ---------------------------------------------------------------------- */
    /* Lifecycle                                                               */
    /* ---------------------------------------------------------------------- */

    public void open() {
        plugin.noteTridentMenuActivity(player);
        // ✅ Register BEFORE rendering so Nexo can refresh us
        iconResolver.registerSession(this);

        buildInventory();
        player.openInventory(inventory);
        scheduleProfilePictureRefresh(1);
    }

    public void close() {
        // ✅ Clean up when inventory closes
        iconResolver.unregisterSession(this);
    }

    public void openPage(String pageId) {
        if (!menu.pages().containsKey(pageId)) {
            plugin.menuDebug(
                    player,
                    "openPage MISSING pageId=" + pageId + " knownPages=" + menu.pages().keySet()
            );
            return;
        }

        plugin.noteTridentMenuActivity(player);
        this.currentPage = pageId;
        plugin.menuDebug(player, "openPage -> " + pageId + " title=" + resolveMenuTitle());
        buildInventory();
        player.openInventory(inventory);
        iconResolver.registerSession(this);
        scheduleProfilePictureRefresh(1);
    }

    /**
     * Called by NexoIconResolver when Nexo finishes loading.
     */
    /**
     * Re-renders items. When the player is already viewing this menu, updates the open
     * inventory in place so we do not spam {@code openInventory} (which breaks tab clicks
     * and conflicts with profile/Nexo refresh).
     */
    public void refresh() {
        MenuPageDefinition page = menu.pages().get(currentPage);
        if (page == null) {
            return;
        }

        boolean viewing =
                player.isOnline()
                        && inventory != null
                        && player.getOpenInventory().getTopInventory() == inventory
                        && player.getOpenInventory().getTopInventory().getHolder() instanceof MenuHolder mh
                        && mh.session() == this;

        if (viewing) {
            inventory.clear();
            MenuRenderer.renderTabs(this);
            MenuRenderer.renderPage(this, page);
            return;
        }

        buildInventory();

        boolean stillViewingOurSession =
                player.isOnline()
                        && player.getOpenInventory().getTopInventory().getHolder() instanceof MenuHolder mh
                        && mh.session() == this;

        if (stillViewingOurSession) {
            player.openInventory(inventory);
            iconResolver.registerSession(this);
        }
    }

    private void buildInventory() {
        MenuPageDefinition page = menu.pages().get(currentPage);
        if (page == null) {
            return;
        }

        MenuHolder holder = new MenuHolder(this);
        inventory = Bukkit.createInventory(
                holder,
                menu.size(),
                color(resolveMenuTitle())
        );
        holder.bindInventory(inventory);

        MenuRenderer.renderTabs(this);
        MenuRenderer.renderPage(this, page);
    }

    public boolean isOnPage(String page) {
        return page != null && page.equalsIgnoreCase(currentPage);
    }

    /* ---------------------------------------------------------------------- */
    /* Interaction                                                             */
    /* ---------------------------------------------------------------------- */

    public void handleClick(int slot) {

        plugin.menuDebug(
                player,
                "handleClick slot=" + slot + " currentPage=" + currentPage
                        + " tabCount=" + menu.tabs().size()
        );

        for (MenuTabDefinition tab : menu.tabs().values()) {
            if (tab.slot() == slot) {
                plugin.menuDebug(player, "tab route tabId=" + tab.id() + " -> page=" + tab.page());
                openPage(tab.page());
                return;
            }
        }

        if (isOnPage("profile_main") && (slot == 23 || slot == 24 || slot == 32 || slot == 33)) {
            plugin.openCosmeticsHub(player);
            return;
        }

        if (slot == 42 || slot == 43 || slot == 51 || slot == 52) {
            plugin.openRanksViewer(player);
            return;
        }

        // Page items (slot + multi-slot)
        MenuItemDefinition item =
                menu.pages()
                        .get(currentPage)
                        .items()
                        .values()
                        .stream()
                        .filter(i ->
                                (i.slot() != null && i.slot() == slot)
                                        || (i.isMultiSlot() && i.slots().contains(slot))
                        )
                        // If multiple items share the same slot, prefer the actionable one.
                        .sorted((a, b) -> Boolean.compare(b.action() != null, a.action() != null))
                        .findFirst()
                        .orElse(null);

        if (item != null && item.action() != null) {
            executor.execute(this, item.action());
        }
    }

    /* ---------------------------------------------------------------------- */
    /* Getters                                                                 */
    /* ---------------------------------------------------------------------- */

    public Player player() {
        return player;
    }

    public Inventory inventory() {
        return inventory;
    }

    public MenuDefinition menu() {
        return menu;
    }

    public String currentPage() {
        return currentPage;
    }

    public NexoIconResolver iconResolver() {
        return iconResolver;
    }

    /* ---------------------------------------------------------------------- */

    private String resolveMenuTitle() {
        for (MenuTabDefinition tab : menu.tabs().values()) {
            if (!tab.page().equalsIgnoreCase(currentPage)) {
                continue;
            }

            if (tab.title() != null && !tab.title().isBlank()) {
                return tab.title();
            }
            break;
        }

        return menu.title();
    }

    private String color(String s) {
        return s == null ? "" : s.replace("&", "§");
    }

    private void scheduleProfilePictureRefresh(int attempt) {
        if (!isOnPage("profile_main")) {
            return;
        }
        if (attempt > 3) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (!isOnPage("profile_main")) {
                return;
            }
            if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof MenuHolder holder)
                    || holder.session() != this) {
                return;
            }
            refresh();
            scheduleProfilePictureRefresh(attempt + 1);
        }, 10L);
    }
}
