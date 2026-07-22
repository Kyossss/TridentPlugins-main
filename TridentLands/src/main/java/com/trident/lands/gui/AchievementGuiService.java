package com.trident.lands.gui;

import com.trident.lands.service.AchievementService;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class AchievementGuiService {

    private final AchievementService achievementService;
    private final LegacyComponentSerializer legacy = LegacyComponentSerializer.legacyAmpersand();

    public AchievementGuiService(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(player, 27, legacy.deserialize("&aLand Achievements"));
        inventory.setItem(11, item("Builder I", achievementService.progress(player.getUniqueId(), "builder_i"), 100, Material.BRICKS));
        inventory.setItem(13, item("Explorer", achievementService.progress(player.getUniqueId(), "explorer"), 100, Material.COMPASS));
        inventory.setItem(15, item("Merchant", achievementService.progress(player.getUniqueId(), "merchant"), 100, Material.EMERALD));
        player.openInventory(inventory);
    }

    private ItemStack item(String name, int progress, int target, Material material) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.displayName(legacy.deserialize("&e" + name));
        meta.lore(List.of(
                legacy.deserialize("&7Progress: &f" + progress + "/" + target),
                legacy.deserialize(progress >= target ? "&aUnlocked" : "&cLocked")
        ));
        stack.setItemMeta(meta);
        return stack;
    }
}
