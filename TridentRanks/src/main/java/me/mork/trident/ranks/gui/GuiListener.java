package me.mork.trident.ranks.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class GuiListener implements Listener {
    private final PlayerRanksGui playerRanksGui;
    private final LeaderboardsGui leaderboardsGui;
    private final TitlesGui titlesGui;

    public GuiListener(PlayerRanksGui playerRanksGui, LeaderboardsGui leaderboardsGui, TitlesGui titlesGui) {
        this.playerRanksGui = playerRanksGui;
        this.leaderboardsGui = leaderboardsGui;
        this.titlesGui = titlesGui;
    }

    @EventHandler
    public void click(InventoryClickEvent e) {
        if (e.getClickedInventory() == null) return;
        String title = e.getView().getTitle();
        boolean managed = playerRanksGui.isTitle(title) || leaderboardsGui.isTitle(title) || title.equals("TITLES");
        if (!managed) return;

        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;

        if (playerRanksGui.isTitle(title)) {
            playerRanksGui.click(p, e.getRawSlot(), e.getClick());
        } else if (leaderboardsGui.isTitle(title)) {
            leaderboardsGui.click(p, e.getRawSlot(), e.getClick(), title);
        } else if (title.equals("TITLES")) {
            titlesGui.click(p, e.getRawSlot(), e.getClick());
        }
    }
}
