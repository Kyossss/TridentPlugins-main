package com.trident.lands.gui;

import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimFlag;
import com.trident.lands.config.ConfigManager;
import com.trident.lands.service.ClaimFlagService;
import com.trident.lands.service.ClaimManager;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;
import java.util.function.Consumer;

public final class ClaimSettingsGuiService {

    private final GuiConfigManager guiConfig;
    private final GuiSessionRegistry sessionRegistry;
    private final ClaimManager claimManager;
    private final ClaimFlagService flagService;
    private final ConfigManager configManager;
    private final LegacyComponentSerializer legacy = LegacyComponentSerializer.legacyAmpersand();

    public ClaimSettingsGuiService(
            GuiConfigManager guiConfig,
            GuiSessionRegistry sessionRegistry,
            ClaimManager claimManager,
            ClaimFlagService flagService,
            ConfigManager configManager
    ) {
        this.guiConfig = guiConfig;
        this.sessionRegistry = sessionRegistry;
        this.claimManager = claimManager;
        this.flagService = flagService;
        this.configManager = configManager;
    }

    public void open(Player player) {
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null || !claim.ownerUUID().equals(player.getUniqueId())) {
            player.sendRichMessage("<red>You must stand in your own claim.");
            return;
        }
        MenuDefinition menu = guiConfig.menu("claim-settings-menu");
        if (menu == null) {
            player.sendRichMessage("<red>claim-settings-menu is missing in gui.yml");
            return;
        }

        Inventory inventory = Bukkit.createInventory(player, menu.size(), legacy.deserialize(menu.title()));
        java.util.Map<Integer, Consumer<Player>> handlers = new java.util.HashMap<>();
        for (MenuItemDefinition item : menu.items().values()) {
            String value = value(item.key(), claim);
            inventory.setItem(item.slot(), GuiItemFactory.item(item, value));
            Consumer<Player> handler = handler(item.key(), claim);
            if (handler != null) {
                handlers.put(item.slot(), handler);
            }
        }
        GuiItemFactory.fillEmptySlots(inventory, guiConfig.fillerItem());
        sessionRegistry.register(player, handlers);
        player.openInventory(inventory);
    }

    private Consumer<Player> handler(String key, Claim claim) {
        return switch (key) {
            case "pvp" -> p -> toggleFlag(p, claim, ClaimFlag.ALLOW_PVP);
            case "mob-spawn" -> p -> toggleFlag(p, claim, ClaimFlag.ALLOW_MOB_SPAWN);
            case "explosions" -> p -> toggleFlag(p, claim, ClaimFlag.ALLOW_EXPLOSIONS);
            case "redstone" -> p -> toggleFlag(p, claim, ClaimFlag.ALLOW_REDSTONE);
            case "chest-access" -> p -> toggleFlag(p, claim, ClaimFlag.ALLOW_CHEST_ACCESS);
            case "rename" -> p -> {
                claim.setName("Claim of " + p.getName());
                claimManager.updateMeta(claim);
                open(p);
            };
            case "icon" -> p -> {
                List<String> iconCycle = configManager.current().icons().available();
                if (iconCycle.isEmpty()) {
                    return;
                }
                int current = iconCycle.indexOf(claim.icon());
                int next = (current + 1) % iconCycle.size();
                claim.setIcon(iconCycle.get(next));
                claimManager.updateMeta(claim);
                open(p);
            };
            default -> null;
        };
    }

    private void toggleFlag(Player player, Claim claim, ClaimFlag flag) {
        boolean next = !flagService.getFlag(claim, flag);
        flagService.setFlag(claim, flag, next).thenRun(() -> open(player));
    }

    private String value(String key, Claim claim) {
        return switch (key) {
            case "pvp" -> String.valueOf(flagService.getFlag(claim, ClaimFlag.ALLOW_PVP));
            case "mob-spawn" -> String.valueOf(flagService.getFlag(claim, ClaimFlag.ALLOW_MOB_SPAWN));
            case "explosions" -> String.valueOf(flagService.getFlag(claim, ClaimFlag.ALLOW_EXPLOSIONS));
            case "redstone" -> String.valueOf(flagService.getFlag(claim, ClaimFlag.ALLOW_REDSTONE));
            case "chest-access" -> String.valueOf(flagService.getFlag(claim, ClaimFlag.ALLOW_CHEST_ACCESS));
            case "rename" -> claim.name();
            case "icon" -> claim.icon();
            default -> "N/A";
        };
    }

}
