package me.mork.backpack.gui;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.config.model.TierDefinition;
import me.mork.backpack.nexo.NexoHook;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Objects;

public final class TierUnlockConfirmGUI {

    private static final int SIZE = 27;
    public static final int CONFIRM_SLOT = 11;
    public static final int CANCEL_SLOT = 15;

    private TierUnlockConfirmGUI() {}

    public static void open(
            Player player,
            TierDefinition tier,
            BackpackConfig config
    ) {
        Objects.requireNonNull(player);
        Objects.requireNonNull(tier);
        Objects.requireNonNull(config);

        Inventory inv = Bukkit.createInventory(
                player,
                SIZE,
                config.getConfirmTitle(tier.getTier())
        );

        inv.setItem(CONFIRM_SLOT,
                build(
                        config.getConfirmMaterial(),
                        config.getConfirmNexo(),
                        config.getConfirmName(),
                        config.getConfirmLore()
                )
        );

        inv.setItem(CANCEL_SLOT,
                build(
                        config.getCancelMaterial(),
                        config.getCancelNexo(),
                        config.getCancelName(),
                        config.getCancelLore()
                )
        );

        player.openInventory(inv);
    }

    private static ItemStack build(
            Material fallback,
            String nexo,
            String name,
            java.util.List<String> lore
    ) {
        ItemStack item = NexoHook.createItem(nexo);
        if (item == null) {
            item = new ItemStack(fallback);
        }

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
