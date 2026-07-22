package me.mork.trident.showcase.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.config.ShowcaseConfig;
import me.mork.trident.showcase.model.CatalogItem;
import me.mork.trident.showcase.nexo.NexoUtil;
import me.mork.trident.showcase.storage.ShowcaseStorage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ShowcaseMenus {

    private static final int PAGE_SIZE = 28;

    private ShowcaseMenus() {}

    public static void openCatalogPick(Player player, TridentShowcase plugin) {
        ShowcaseConfig cfg = plugin.showcaseConfig();
        ShowcaseStorage storage = plugin.storage();
        List<CatalogItem> items = storage.catalogList();
        ShowcaseMenuHolder holder = new ShowcaseMenuHolder(ShowcaseMenuHolder.Kind.CATALOG_PICK, player.getUniqueId());
        Inventory inv = Bukkit.createInventory(holder, 54, cfg.guiTitle("catalog-pick"));
        holder.bind(inv);
        int slot = 0;
        for (CatalogItem cat : items) {
            if (slot >= PAGE_SIZE) {
                break;
            }
            ItemStack icon = NexoUtil.createItem(cat.nexoId());
            if (icon == null) {
                icon = new ItemStack(Material.BARRIER);
            }
            icon = icon.clone();
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.displayName(parseName(plugin, cat.displayName()));
                List<Component> lore = new ArrayList<>();
                lore.add(Component.text("Id: ", NamedTextColor.GRAY).append(Component.text(cat.key(), NamedTextColor.WHITE)));
                lore.add(Component.text("Nexo: ", NamedTextColor.GRAY).append(Component.text(cat.nexoId(), NamedTextColor.AQUA)));
                meta.lore(lore);
                icon.setItemMeta(meta);
            }
            inv.setItem(slot++, icon);
        }
        player.openInventory(inv);
    }

    public static void openAdminCatalog(Player player, TridentShowcase plugin, int page) {
        ShowcaseConfig cfg = plugin.showcaseConfig();
        ShowcaseStorage storage = plugin.storage();
        List<CatalogItem> items = storage.catalogList();
        ShowcaseMenuHolder holder = new ShowcaseMenuHolder(ShowcaseMenuHolder.Kind.ADMIN_CATALOG, player.getUniqueId());
        holder.setAdminPage(page);
        Inventory inv = Bukkit.createInventory(holder, 54, cfg.guiTitle("admin-catalog"));
        holder.bind(inv);
        int start = page * PAGE_SIZE;
        int slot = 0;
        for (int i = start; i < items.size() && slot < PAGE_SIZE; i++) {
            CatalogItem cat = items.get(i);
            ItemStack icon = NexoUtil.createItem(cat.nexoId());
            if (icon == null) {
                icon = new ItemStack(Material.BARRIER);
            }
            icon = icon.clone();
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.displayName(parseName(plugin, cat.displayName()));
                List<Component> lore = loreForCatalogSummary(cat);
                lore.add(Component.empty());
                lore.add(Component.text("Click to edit", NamedTextColor.YELLOW));
                meta.lore(lore);
                icon.setItemMeta(meta);
            }
            inv.setItem(slot++, icon);
        }
        if (page > 0) {
            inv.setItem(45, named(Material.ARROW, Component.text("Previous page", NamedTextColor.GOLD)));
        }
        inv.setItem(49, named(Material.BARRIER, Component.text("Close", NamedTextColor.RED)));
        if (start + PAGE_SIZE < items.size()) {
            inv.setItem(53, named(Material.ARROW, Component.text("Next page", NamedTextColor.GOLD)));
        }
        player.openInventory(inv);
    }

    public static void openAdminEdit(Player player, TridentShowcase plugin, String catalogKey) {
        ShowcaseStorage storage = plugin.storage();
        CatalogItem cat = storage.catalog(catalogKey);
        if (cat == null) {
            return;
        }
        ShowcaseConfig cfg = plugin.showcaseConfig();
        ShowcaseMenuHolder holder = new ShowcaseMenuHolder(ShowcaseMenuHolder.Kind.ADMIN_EDIT, player.getUniqueId());
        holder.setCatalogKey(catalogKey);
        Inventory inv = Bukkit.createInventory(holder, 27, cfg.guiTitle("admin-edit"));
        holder.bind(inv);
        fillEdit(plugin, inv, holder, cat);
        player.openInventory(inv);
    }

    public static void fillEdit(TridentShowcase plugin, Inventory inv, ShowcaseMenuHolder holder, CatalogItem cat) {
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, new ItemStack(Material.GRAY_STAINED_GLASS_PANE));
        }
        inv.setItem(4, named(Material.NAME_TAG, Component.text("Rename (chat)", NamedTextColor.LIGHT_PURPLE),
                Component.text("Click, then type the new name in chat.", NamedTextColor.GRAY)));
        inv.setItem(10, named(Material.RED_CONCRETE, Component.text("Price -100", NamedTextColor.RED)));
        inv.setItem(11, named(Material.RED_WOOL, Component.text("Price -10", NamedTextColor.RED)));
        inv.setItem(12, named(Material.LIME_WOOL, Component.text("Price +10", NamedTextColor.GREEN)));
        inv.setItem(13, named(Material.LIME_CONCRETE, Component.text("Price +100", NamedTextColor.GREEN)));
        inv.setItem(14, previewItem(plugin, cat));
        inv.setItem(15, named(Material.RED_WOOL, Component.text("Stock -10", NamedTextColor.RED)));
        inv.setItem(16, named(Material.RED_CONCRETE, Component.text("Stock -1", NamedTextColor.RED)));
        inv.setItem(17, named(Material.LIME_CONCRETE, Component.text("Stock +1", NamedTextColor.GREEN)));
        inv.setItem(18, named(Material.LIME_WOOL, Component.text("Stock +10", NamedTextColor.GREEN)));
        inv.setItem(22, named(Material.OAK_DOOR, Component.text("Back to list", NamedTextColor.GOLD)));
        String deleteLine = holder.confirmDelete()
                ? "Confirm delete (click again)"
                : "Delete item & showcases";
        inv.setItem(26, named(Material.TNT, Component.text(deleteLine, NamedTextColor.DARK_RED)));
    }

    public static void openPurchase(
            Player player,
            TridentShowcase plugin,
            UUID placementId,
            String catalogKey) {
        ShowcaseStorage storage = plugin.storage();
        CatalogItem cat = storage.catalog(catalogKey);
        if (cat == null) {
            return;
        }
        ShowcaseConfig cfg = plugin.showcaseConfig();
        ShowcaseMenuHolder holder = new ShowcaseMenuHolder(ShowcaseMenuHolder.Kind.PURCHASE, player.getUniqueId());
        holder.setCatalogKey(catalogKey);
        holder.setPlacementId(placementId);
        holder.setPurchaseQuantity(1);
        Inventory inv = Bukkit.createInventory(holder, 27, cfg.guiTitle("purchase"));
        holder.bind(inv);
        fillPurchase(plugin, holder, inv, cat);
        player.openInventory(inv);
    }

    public static void fillPurchase(TridentShowcase plugin, ShowcaseMenuHolder holder, Inventory inv, CatalogItem cat) {
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, new ItemStack(Material.BLACK_STAINED_GLASS_PANE));
        }
        int qty = holder.purchaseQuantity();
        long unit = cat.price();
        long total = safeMultiply(unit, qty);
        inv.setItem(10, named(Material.RED_CONCRETE, Component.text("-8", NamedTextColor.RED)));
        inv.setItem(11, named(Material.RED_WOOL, Component.text("-1", NamedTextColor.RED)));
        ItemStack display = previewItem(plugin, cat);
        ItemMeta dm = display.getItemMeta();
        if (dm != null) {
            List<Component> lore = new ArrayList<>(dm.lore() != null ? dm.lore() : List.of());
            lore.add(Component.empty());
            lore.add(Component.text("Unit price: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(unit), NamedTextColor.GREEN)));
            if (cat.unlimitedStock()) {
                lore.add(Component.text("Stock: unlimited", NamedTextColor.AQUA));
            } else {
                lore.add(Component.text("Stock: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(cat.stock()), NamedTextColor.AQUA)));
            }
            lore.add(Component.text("Quantity: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(qty), NamedTextColor.WHITE)));
            lore.add(Component.text("Total: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(total), NamedTextColor.GOLD)));
            lore.add(Component.empty());
            lore.add(Component.text("Hover this icon for details.", NamedTextColor.DARK_GRAY));
            dm.lore(lore);
            display.setItemMeta(dm);
        }
        display.setAmount(Math.min(64, Math.max(1, qty)));
        inv.setItem(13, display);
        inv.setItem(15, named(Material.LIME_WOOL, Component.text("+1", NamedTextColor.GREEN)));
        inv.setItem(16, named(Material.LIME_CONCRETE, Component.text("+8", NamedTextColor.GREEN)));
        inv.setItem(22, named(Material.LIME_STAINED_GLASS_PANE, Component.text("Confirm purchase", NamedTextColor.GREEN)));
        inv.setItem(26, named(Material.BARRIER, Component.text("Cancel", NamedTextColor.RED)));
    }

    private static long safeMultiply(long unit, int qty) {
        try {
            long t = Math.multiplyExact(unit, qty);
            return Math.max(0L, t);
        } catch (ArithmeticException ex) {
            return Long.MAX_VALUE;
        }
    }

    private static ItemStack previewItem(TridentShowcase plugin, CatalogItem cat) {
        ItemStack icon = NexoUtil.createItem(cat.nexoId());
        if (icon == null) {
            icon = new ItemStack(Material.PAPER);
        }
        icon = icon.clone();
        ItemMeta meta = icon.getItemMeta();
        if (meta != null) {
            meta.displayName(parseName(plugin, cat.displayName()));
            icon.setItemMeta(meta);
        }
        return icon;
    }

    private static List<Component> loreForCatalogSummary(CatalogItem cat) {
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Price: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(cat.price()), NamedTextColor.GREEN)));
        if (cat.unlimitedStock()) {
            lore.add(Component.text("Stock: unlimited", NamedTextColor.AQUA));
        } else {
            lore.add(Component.text("Stock: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(cat.stock()), NamedTextColor.AQUA)));
        }
        lore.add(Component.text("Nexo: ", NamedTextColor.GRAY).append(Component.text(cat.nexoId(), NamedTextColor.AQUA)));
        return lore;
    }

    private static ItemStack named(Material mat, Component name, Component... lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            if (lore.length > 0) {
                meta.lore(List.of(lore));
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private static Component parseName(TridentShowcase plugin, String raw) {
        try {
            return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(raw);
        } catch (Exception ex) {
            return Component.text(raw);
        }
    }
}
