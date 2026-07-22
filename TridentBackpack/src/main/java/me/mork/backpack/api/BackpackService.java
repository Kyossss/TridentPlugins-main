package me.mork.backpack.api;

import me.mork.core.service.TridentService;
import org.bukkit.entity.Player;

public interface BackpackService extends TridentService {

    /**
     * Opens the player's backpack at their default page.
     */
    void openBackpack(Player player);

    /**
     * Opens a specific backpack page.
     */
    void openBackpack(Player player, int page);

    /**
     * @return highest unlocked tier for the given page
     */
    int getUnlockedTier(Player player, int page);
}
