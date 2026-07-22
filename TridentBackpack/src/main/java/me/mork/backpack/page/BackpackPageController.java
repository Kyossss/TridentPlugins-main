package me.mork.backpack.page;

import org.bukkit.entity.Player;

public interface BackpackPageController {

    /**
     * Opens a specific backpack page.
     */
    void openPage(Player player, int page);

    /**
     * Opens the next available page.
     */
    void nextPage(Player player, int currentPage);

    /**
     * Opens the previous available page.
     */
    void previousPage(Player player, int currentPage);
}
