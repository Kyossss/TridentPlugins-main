package com.trident.lands.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class GuiItemFactory {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private GuiItemFactory() {
    }

    public static ItemStack item(MenuItemDefinition def, String value) {
        ItemStack stack = new ItemStack(def.material() == null ? Material.STONE : def.material());
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.displayName(LEGACY.deserialize(def.name().replace("{value}", value == null ? "" : value)));
        List<Component> lore = new ArrayList<>();
        for (String line : def.lore()) {
            lore.add(LEGACY.deserialize(line.replace("{value}", value == null ? "" : value)));
        }
        meta.lore(lore);
        if (def.customModelData() != null) {
            meta.setCustomModelData(def.customModelData());
        }
        stack.setItemMeta(meta);
        return stack;
    }

    public static void fillEmptySlots(Inventory inventory, MenuItemDefinition filler) {
        if (filler == null) {
            return;
        }
        ItemStack item = item(filler, "");
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, item);
            }
        }
    }
}
