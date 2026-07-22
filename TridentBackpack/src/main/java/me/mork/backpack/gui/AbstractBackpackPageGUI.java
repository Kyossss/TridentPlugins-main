package me.mork.backpack.gui;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.config.model.PageDefinition;
import me.mork.backpack.config.model.TierDefinition;
import me.mork.backpack.config.model.UnlockDefinition;
import me.mork.backpack.config.model.UnlockType;
import me.mork.backpack.profile.BackpackProfileKeys;
import me.mork.backpack.profile.ProfileDataAccess;
import me.mork.backpack.state.BackpackStorageState;
import me.mork.backpack.ui.BackpackContext;
import me.mork.backpack.ui.BackpackContextImpl;
import me.mork.backpack.ui.BackpackProgressBar;
import me.mork.backpack.ui.BackpackProgressLoreBuilder;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public abstract class AbstractBackpackPageGUI {

    protected static final int STORAGE_START = 0;
    protected static final int STORAGE_END = 44;
    protected static final int INVENTORY_SIZE = 54;

    protected final BackpackConfig config;
    protected final int page;
    private final TridentCoreApi core;

    protected AbstractBackpackPageGUI(
            BackpackConfig config,
            int page,
            TridentCoreApi core
    ) {
        this.config = Objects.requireNonNull(config);
        this.page = page;
        this.core = Objects.requireNonNull(core);
    }

    public final void open(Player player, BackpackContext context) {

        Objects.requireNonNull(player);
        Objects.requireNonNull(context);

        BackpackGuiHolder holder = new BackpackGuiHolder(context);

        Inventory inventory = Bukkit.createInventory(
                holder,
                INVENTORY_SIZE,
                config.getTitle(page)
        );

        holder.setInventory(inventory);
        if (context instanceof BackpackContextImpl contextImpl) {
            contextImpl.setRefreshCallback(() -> refreshInventory(player, context, inventory));
        }

        /* ========================= */
        /* === STORAGE STATE === */
        /* ========================= */

        TridentProfile profile = core.getProfileLookup()
                .getProfile(player.getUniqueId());

        BackpackStorageState storage = null;
        if (profile != null) {
            storage = ProfileDataAccess.get(
                    profile,
                    BackpackProfileKeys.STORAGE_STATE,
                    BackpackStorageState.class
            );
        }

        if (storage == null) {
            storage = new BackpackStorageState();
        }

        ItemStack[] contents = storage.getPage(page);
        if (config.isDebugStorage()) {
            int nonNull = 0;
            for (ItemStack item : contents) {
                if (item != null) {
                    nonNull++;
                }
            }
            Bukkit.getLogger().info(
                    "[BackpackStorage] load page=" + page + " items=" + nonNull
            );
        }
        renderInventory(player, context, inventory, contents);

        player.openInventory(inventory);
    }

    /* ========================= */
    /* === STORAGE === */
    /* ========================= */

    protected void renderStorage(
            Inventory inventory,
            int unlockedRows,
            ItemStack[] contents
    ) {
        int unlockedSlots = unlockedRows * 9;
        PageDefinition pageDefinition = config.getPage(page);

        for (int slot = STORAGE_START; slot <= STORAGE_END; slot++) {
            if (slot < unlockedSlots) {
                ItemStack item = slot < contents.length ? contents[slot] : null;
                if (item != null) {
                    inventory.setItem(slot, item);
                } else {
                    inventory.setItem(slot, null);
                }
            } else {
                int row = (slot / 9) + 1;
                inventory.setItem(slot, buildLockedRowItem(pageDefinition, row));
            }
        }
    }

    /* ========================= */
    /* === NAVIGATION === */
    /* ========================= */

    protected void renderNavigation(Inventory inventory) {

        ItemStack prevMain = BackpackItemFactory.prevPage(config);
        ItemStack prevFiller = BackpackItemFactory.emptyButton();
        BackpackItemFactory.applyLoreOnly(prevMain, prevFiller, true);
        inventory.setItem(45, prevFiller.clone());
        inventory.setItem(46, prevMain.clone());

        ItemStack nextMain = BackpackItemFactory.nextPage(config);
        ItemStack nextFiller = BackpackItemFactory.emptyButton();
        BackpackItemFactory.applyLoreOnly(nextMain, nextFiller, true);
        inventory.setItem(52, nextFiller.clone());
        inventory.setItem(53, nextMain.clone());
    }


    private ItemStack buildLockedRowItem(PageDefinition pageDefinition, int row) {
        ItemStack locked = BackpackItemFactory.lockedStorage(config);
        ItemMeta meta = locked.getItemMeta();
        if (meta == null) {
            return locked;
        }

        List<String> lore = new java.util.ArrayList<>();
        lore.add("§7Row " + row + ": §cLocked");

        if (pageDefinition != null) {
            TierDefinition tier = pageDefinition.getTier(row);
            UnlockDefinition unlock = tier != null ? tier.getUnlock() : null;
            if (unlock != null && unlock.getType() == UnlockType.RANK && unlock.getRank() != null) {
                lore.add("§7Requires: §f" + resolveRankDisplay(unlock.getRank()));
            } else if (unlock != null && unlock.getType() == UnlockType.FREE) {
                lore.add("§7Requires: §aNone");
            }
        }

        meta.setLore(lore);
        locked.setItemMeta(meta);
        return locked;
    }

    private String resolveRankDisplay(String rankId) {
        if (rankId == null || rankId.isBlank()) {
            return "None";
        }

        Plugin ranksPlugin = Bukkit.getPluginManager().getPlugin("TridentRanks");
        if (ranksPlugin == null) {
            return rankId;
        }

        File ranksFile = new File(ranksPlugin.getDataFolder(), "ranks.yml");
        if (!ranksFile.exists()) {
            return rankId;
        }

        YamlConfiguration ranksConfig = YamlConfiguration.loadConfiguration(ranksFile);
        String directPath = "ranks." + rankId + ".display";
        String lowerPath = "ranks." + rankId.toLowerCase(Locale.ROOT) + ".display";
        String display = ranksConfig.getString(directPath);
        if (display == null || display.isBlank()) {
            display = ranksConfig.getString(lowerPath);
        }
        if (display == null || display.isBlank()) {
            return rankId;
        }
        return display.replace('&', '§');
    }

    private void refreshInventory(
            Player player,
            BackpackContext context,
            Inventory inventory
    ) {
        ItemStack[] contents = new ItemStack[45];
        for (int slot = STORAGE_START; slot <= STORAGE_END; slot++) {
            contents[slot] = inventory.getItem(slot);
        }
        renderInventory(player, context, inventory, contents);
    }

    private void renderInventory(
            Player player,
            BackpackContext context,
            Inventory inventory,
            ItemStack[] contents
    ) {
        ItemStack[] safeContents = contents;
        if (safeContents == null || safeContents.length < 45) {
            safeContents = new ItemStack[45];
        }

        renderStorage(inventory, context.unlockedRows(), safeContents);
        renderNavigation(inventory);

        List<String> lore = BackpackProgressLoreBuilder.build(player, context);
        BackpackProgressBar.render(
                inventory,
                context.unlockedRows(),
                context.maxRows(),
                config,
                lore
        );
    }
}
