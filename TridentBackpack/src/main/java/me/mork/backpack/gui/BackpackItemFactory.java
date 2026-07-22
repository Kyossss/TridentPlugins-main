package me.mork.backpack.gui;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.config.model.TierDefinition;
import me.mork.backpack.config.model.UnlockDefinition;
import me.mork.backpack.config.model.UnlockType;
import me.mork.backpack.nexo.NexoHook;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;

public final class BackpackItemFactory {

    private BackpackItemFactory() {}

    /* ============================================================
       CONSTANTS
       ============================================================ */

    private static final String LOCKED_SLOT_NAME = "§cLocked Slot";
    private static final List<String> LOCKED_SLOT_LORE =
            List.of("§7Unlock higher tiers to use this slot.");

    private static final String PREV_PAGE_NAME = "§ePrevious Page";
    private static final String NEXT_PAGE_NAME = "§eNext Page";

    /* ============================================================
       STORAGE SLOTS
       ============================================================ */

    public static ItemStack lockedStorage(BackpackConfig config) {
        Objects.requireNonNull(config, "config cannot be null");

        return build(
                config.getUiLockedSlotMaterial(),
                config.getUiLockedSlotNexo(),
                LOCKED_SLOT_NAME,
                LOCKED_SLOT_LORE
        );
    }

    public static ItemStack unlockedStorage(BackpackConfig config) {
        Objects.requireNonNull(config, "config cannot be null");

        Material material = config.getUiUnlockedSlotMaterial();
        String nexo = config.getUiUnlockedSlotNexo();
        if (material == null && nexo == null) {
            return null;
        }

        Material fallback = material != null
                ? material
                : config.getUiLockedSlotMaterial();

        return build(
                fallback,
                nexo,
                "§aUnlocked Slot",
                List.of("§7Unlocked slot.")
        );
    }

    /* ============================================================
       TIER PROGRESS / UNLOCK ITEMS
       ============================================================ */

    public static ItemStack tierProgressItem(
            BackpackConfig config,
            TierDefinition tier,
            int unlockedTier
    ) {
        Objects.requireNonNull(config, "config cannot be null");
        Objects.requireNonNull(tier, "tier cannot be null");

        boolean unlocked = tier.getTier() <= unlockedTier;

        String nexoKey =
                config.getTierProgressNexo(tier.getTier());

        Material fallback = unlocked
                ? Material.LIME_STAINED_GLASS_PANE
                : Material.WHITE_STAINED_GLASS_PANE;

        List<String> lore = unlocked
                ? List.of("§aUnlocked")
                : List.of(
                "§7Unlock requirement:",
                formatUnlock(tier.getUnlock())
        );

        return build(
                fallback,
                nexoKey,
                (unlocked ? "§aTier " : "§fTier ") + tier.getTier(),
                lore
        );
    }

    /* ============================================================
       NAVIGATION BUTTONS
       ============================================================ */

    public static ItemStack prevPage(BackpackConfig config) {
        Objects.requireNonNull(config, "config cannot be null");

        return build(
                config.getPrevPageMaterial(),
                config.getPrevPageNexo(),
                PREV_PAGE_NAME,
                List.of("§7Go to the previous page.")
        );
    }

    public static ItemStack nextPage(BackpackConfig config) {
        Objects.requireNonNull(config, "config cannot be null");

        return build(
                config.getNextPageMaterial(),
                config.getNextPageNexo(),
                NEXT_PAGE_NAME,
                List.of("§7Go to the next page.")
        );
    }

    /* ============================================================
       INTERNAL BUILDER
       ============================================================ */

    private static ItemStack build(
            Material fallback,
            String nexoKey,
            String name,
            List<String> lore
    ) {
        ItemStack item = NexoHook.createItem(nexoKey);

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


    public static void applyLoreOnly(ItemStack source, ItemStack target, boolean copyName) {
        if (source == null || target == null) {
            return;
        }
        ItemMeta sourceMeta = source.getItemMeta();
        ItemMeta targetMeta = target.getItemMeta();
        if (sourceMeta == null || targetMeta == null) {
            return;
        }

        targetMeta.setLore(sourceMeta.hasLore() ? sourceMeta.getLore() : null);
        if (copyName) {
            targetMeta.setDisplayName(sourceMeta.hasDisplayName() ? sourceMeta.getDisplayName() : null);
        }
        target.setItemMeta(targetMeta);
    }

    public static ItemStack emptyButton() {
        ItemStack item = NexoHook.createItem("empty_button");
        if (item != null) {
            return item;
        }
        return new ItemStack(Material.GLASS_PANE);
    }

    private static String formatUnlock(UnlockDefinition unlock) {
        Objects.requireNonNull(unlock, "unlock cannot be null");

        return switch (unlock.getType()) {
            case FREE -> "§aFree";
            case PEARL -> "§bPearls: §f" + unlock.getCost();
            case SHELL -> "§fShells: §f" + unlock.getCost();
            case RANK -> "§eRank: §f" + unlock.getRank();
        };
    }
}
