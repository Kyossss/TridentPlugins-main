package me.mork.trident.ranks.gui;

import me.mork.trident.ranks.config.Configs;
import me.mork.trident.ranks.service.ConfirmService;
import me.mork.trident.ranks.service.RankService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class TitlesGui {
    private final Configs configs;
    private final RankService service;
    private final ConfirmService confirmService;
    private PlayerRanksGui playerRanksGui;

    public TitlesGui(Configs configs, RankService service, ConfirmService confirmService) {
        this.configs = configs;
        this.service = service;
        this.confirmService = confirmService;
    }

    public void setPlayerRanksGui(PlayerRanksGui playerRanksGui) {
        this.playerRanksGui = playerRanksGui;
    }

    public void open(Player p) {
        Inventory inv = Bukkit.createInventory(p, 54, "TITLES");
        inv.setItem(0, item(p, Material.ARROW, "§aBack", "§8back"));
        inv.setItem(8, item(p, Material.BARRIER, "§cClear Equipped Title", "§7Right click any title to clear."));
        int slot = 10;
        for (Configs.TitleConfig title : configs.titles().values()) {
            if (title.permission() != null && !p.hasPermission(title.permission())) continue;
            boolean equipped = title.id().equals(service.data(p).equippedTitleId);
            inv.setItem(slot++, item(p, title.material(),
                    (equipped ? "§a" : "§f") + service.color(title.display()),
                    equipped ? "§7Currently equipped" : "§7Left click to equip",
                    "§7Right click to unequip",
                    "§8id=" + title.id()));
            if (slot % 9 == 8) slot += 2;
            if (slot >= 53) break;
        }
        p.openInventory(inv);
    }

    public void click(Player p, int slot, ClickType clickType) {
        if (slot == 0) {
            playerRanksGui.open(p);
            return;
        }
        if (slot == 8) {
            service.clearTitle(p);
            p.sendMessage("§aTitle cleared.");
            open(p);
            return;
        }
        ItemStack item = p.getOpenInventory().getTopInventory().getItem(slot);
        if (item == null || item.getItemMeta() == null || item.getItemMeta().getLore() == null) return;
        String id = item.getItemMeta().getLore().stream().filter(l -> l.startsWith("§8id=")).map(l -> l.substring(5)).findFirst().orElse(null);
        if (id == null) return;

        if (clickType.isRightClick()) {
            service.clearTitle(p);
            p.sendMessage("§aTitle unequipped.");
            open(p);
            return;
        }

        Configs.TitleConfig titleConfig = configs.titles().get(id);
        if (titleConfig != null && titleConfig.safeConfirm()) {
            if (!confirmService.confirm(p.getUniqueId(), "title:" + id, configs.general().confirmSeconds())) {
                p.sendMessage("§eClick again to confirm title equip.");
                return;
            }
        }
        service.setTitle(p, id);
        p.sendMessage("§aTitle equipped.");
        open(p);
    }

    private ItemStack item(Player player, Material m, String name, String... loreLine) {
        return RankGuiItemFactory.icon(player, m == null ? Material.NAME_TAG : m, name, loreLine);
    }
}
