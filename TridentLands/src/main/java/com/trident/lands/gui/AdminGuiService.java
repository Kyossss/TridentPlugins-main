package com.trident.lands.gui;

import com.trident.lands.api.ConfigService;
import com.trident.lands.api.GuiService;
import com.trident.lands.config.LandsConfig;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class AdminGuiService implements GuiService {

    private final JavaPlugin plugin;
    private final ConfigService configService;
    private final GuiConfigManager guiConfigManager;
    private final GuiSessionRegistry sessionRegistry;
    private final LegacyComponentSerializer legacy = LegacyComponentSerializer.legacyAmpersand();

    public AdminGuiService(
            JavaPlugin plugin,
            ConfigService configService,
            GuiConfigManager guiConfigManager,
            GuiSessionRegistry sessionRegistry
    ) {
        this.plugin = plugin;
        this.configService = configService;
        this.guiConfigManager = guiConfigManager;
        this.sessionRegistry = sessionRegistry;
        reload();
    }

    @Override
    public void openAdminMenu(Player player) {
        openMenu(player, "admin-menu");
    }

    public void openAdminSettingsMenu(Player player) {
        openMenu(player, "admin-settings-menu");
    }

    private void openMenu(Player player, String menuId) {
        MenuDefinition menu = guiConfigManager.menu(menuId);
        if (menu == null) {
            player.sendRichMessage("<red>" + menuId + " missing in gui.yml");
            return;
        }

        Inventory inventory = Bukkit.createInventory(player, menu.size(), legacy.deserialize(menu.title()));
        Map<Integer, Consumer<Player>> handlers = new HashMap<>();
        LandsConfig cfg = configService.current();

        for (MenuItemDefinition item : menu.items().values()) {
            String value = valueFor(item.key(), cfg);
            inventory.setItem(item.slot(), GuiItemFactory.item(item, value));
            handlers.put(item.slot(), clickHandler(item.key()));
        }
        GuiItemFactory.fillEmptySlots(inventory, guiConfigManager.fillerItem());

        sessionRegistry.register(player, handlers);
        player.openInventory(inventory);
    }

    @Override
    public void reload() {
        guiConfigManager.reload();
    }

    private Consumer<Player> clickHandler(String key) {
        return player -> {
            switch (key.toLowerCase()) {
                case "max-chunks" -> mutateInt("claims.max-chunks-per-player", 10);
                case "claim-cost" -> mutateDouble("claims.cost-per-chunk", 25.0);
                case "teleport-delay" -> mutateInt("teleport.delay", 1);
                case "protection-toggle" -> toggleBool("protection.block-break");
                case "tax-enabled" -> toggleBool("tax.enabled");
                case "upgrade-base-cost" -> mutateDouble("economy.upgrade-cost", 100.0);
                case "marketplace-enabled" -> toggleBool("marketplace.enabled");
                case "default-pvp" -> toggleBool("flags.pvp");
                default -> {
                    return;
                }
            }
            configService.reload();
            openAdminMenu(player);
        };
    }

    private void mutateInt(String path, int add) {
        int current = plugin.getConfig().getInt(path, 0);
        plugin.getConfig().set(path, current + add);
        if (configService.current().claims().saveOnGuiChange()) {
            configService.save();
        }
    }

    private void mutateDouble(String path, double add) {
        double current = plugin.getConfig().getDouble(path, 0.0);
        plugin.getConfig().set(path, current + add);
        if (configService.current().claims().saveOnGuiChange()) {
            configService.save();
        }
    }

    private void toggleBool(String path) {
        boolean current = plugin.getConfig().getBoolean(path);
        plugin.getConfig().set(path, !current);
        if (configService.current().claims().saveOnGuiChange()) {
            configService.save();
        }
    }

    private String valueFor(String key, LandsConfig cfg) {
        return switch (key) {
            case "max-chunks" -> String.valueOf(cfg.claims().maxChunksPerPlayer());
            case "claim-cost" -> String.valueOf(cfg.claims().costPerChunk());
            case "teleport-delay" -> String.valueOf(cfg.teleport().delay());
            case "protection-toggle" -> String.valueOf(cfg.protection().blockBreak());
            case "tax-enabled" -> String.valueOf(cfg.tax().enabled());
            case "upgrade-base-cost" -> String.valueOf(cfg.economy().upgradeCost());
            case "marketplace-enabled" -> String.valueOf(cfg.marketplace().enabled());
            case "default-pvp" -> String.valueOf(cfg.flags().pvp());
            default -> "N/A";
        };
    }
}
