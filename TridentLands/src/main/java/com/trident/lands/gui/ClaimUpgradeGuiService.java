package com.trident.lands.gui;

import com.trident.lands.claim.Claim;
import com.trident.lands.service.ClaimManager;
import com.trident.lands.service.ClaimUpgradeService;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.HashMap;
import java.util.function.Consumer;

public final class ClaimUpgradeGuiService {

    private final GuiConfigManager guiConfig;
    private final GuiSessionRegistry sessionRegistry;
    private final ClaimManager claimManager;
    private final ClaimUpgradeService claimUpgradeService;
    private final LegacyComponentSerializer legacy = LegacyComponentSerializer.legacyAmpersand();

    public ClaimUpgradeGuiService(
            GuiConfigManager guiConfig,
            GuiSessionRegistry sessionRegistry,
            ClaimManager claimManager,
            ClaimUpgradeService claimUpgradeService
    ) {
        this.guiConfig = guiConfig;
        this.sessionRegistry = sessionRegistry;
        this.claimManager = claimManager;
        this.claimUpgradeService = claimUpgradeService;
    }

    public void open(Player player) {
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null || !claim.ownerUUID().equals(player.getUniqueId())) {
            player.sendRichMessage("<red>You must stand in your own claim.");
            return;
        }
        MenuDefinition menu = guiConfig.menu("upgrade-menu");
        if (menu == null) {
            player.sendRichMessage("<red>upgrade-menu missing in gui.yml");
            return;
        }
        Inventory inventory = Bukkit.createInventory(player, menu.size(), legacy.deserialize(menu.title()));
        java.util.Map<Integer, Consumer<Player>> handlers = new HashMap<>();

        for (MenuItemDefinition item : menu.items().values()) {
            String value = String.valueOf(claim.upgradeTier());
            inventory.setItem(item.slot(), GuiItemFactory.item(item, value));
            if (item.key().equalsIgnoreCase("upgrade")) {
                handlers.put(item.slot(), p -> claimUpgradeService.upgrade(claim).thenAccept(success -> {
                    p.sendRichMessage(success ? "<green>Claim upgraded." : "<red>Cannot upgrade.");
                    open(p);
                }));
            }
        }
        GuiItemFactory.fillEmptySlots(inventory, guiConfig.fillerItem());
        sessionRegistry.register(player, handlers);
        player.openInventory(inventory);
    }
}
