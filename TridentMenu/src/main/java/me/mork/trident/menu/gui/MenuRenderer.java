package me.mork.trident.menu.gui;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import me.mork.trident.menu.TridentMenu;
import me.mork.trident.menu.config.MenuItemDefinition;
import me.mork.trident.menu.config.MenuPageDefinition;
import me.mork.trident.menu.config.MenuTabDefinition;
import me.mork.trident.menu.nexo.NexoIconResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MenuRenderer {

    /**
     * Draw {@code profile_picture} after every other item on the page so overlapping slots
     * (e.g. a glass "frame" panel) cannot paint over the head. YAML / config key order is not guaranteed.
     */
    private static int profilePictureDrawLast(MenuItemDefinition a, MenuItemDefinition b) {
        boolean aPic = "profile_picture".equalsIgnoreCase(a.id());
        boolean bPic = "profile_picture".equalsIgnoreCase(b.id());
        if (aPic == bPic) {
            return 0;
        }
        return aPic ? 1 : -1;
    }

    public static void renderPage(MenuSession session, MenuPageDefinition page) {
        Inventory inv = session.inventory();
        NexoIconResolver resolver = session.iconResolver();

        Object backpack = TridentMenu.get().backpack();
        Object ranks = TridentMenu.get().ranks();

        List<MenuItemDefinition> drawOrder = new ArrayList<>(page.items().values());
        drawOrder.sort(MenuRenderer::profilePictureDrawLast);

        for (MenuItemDefinition item : drawOrder) {
            ItemStack stack = resolver.resolve(item.icon());
            if (stack == null) continue;

            if ("profile_picture".equalsIgnoreCase(item.id())) {
                TridentMenu.get().ensureProfileResourcePack(session.player());
                ItemStack profileHead = TridentMenu.get().profileHeadItem(session.player());
                if (profileHead != null && profileHead.getType() == Material.PLAYER_HEAD) {
                    stack = profileHead.clone();
                } else {
                    ItemStack head = new ItemStack(Material.PLAYER_HEAD);
                    if (head.getItemMeta() instanceof SkullMeta sm) {
                        sm.setOwningPlayer(session.player());
                        head.setItemMeta(sm);
                    }
                    stack = head;
                }
            }

            if ("profile_picture".equalsIgnoreCase(item.id()) && stack.getItemMeta() instanceof SkullMeta skullMeta) {
                skullMeta.setOwningPlayer(session.player());
                stack.setItemMeta(skullMeta);
            }

            applyBaseText(item, stack);
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                List<String> lore = meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

                // --------------------------------------------------
                // 🎒 Backpack integration (reflection-safe)
                // --------------------------------------------------
                if (item.id().equalsIgnoreCase("backpack")) {
                    lore.clear();

                    if (backpack != null) {
                        try {
                            int tier = (int) backpack.getClass()
                                    .getMethod(
                                            "getUnlockedTier",
                                            org.bukkit.entity.Player.class,
                                            int.class
                                    )
                                    .invoke(backpack, session.player(), 1);

                            lore.add("§7Tier: §a" + tier);
                            lore.add("§7Click to open your backpack");
                        } catch (Throwable ignored) {
                            lore.add("§cBackpack unavailable");
                        }
                    } else {
                        lore.add("§cBackpack unavailable");
                    }
                }

                // --------------------------------------------------
                // 🏆 Rank integration (reflection-safe)
                // --------------------------------------------------
                if (item.id().equalsIgnoreCase("rank")) {
                    lore.clear();

                    if (ranks != null) {
                        try {
                            Object optionalRank = ranks.getClass()
                                    .getMethod("getActiveRank", UUID.class)
                                    .invoke(ranks, session.player().getUniqueId());

                            if (optionalRank != null) {
                                boolean present = (boolean) optionalRank
                                        .getClass()
                                        .getMethod("isPresent")
                                        .invoke(optionalRank);

                                if (present) {
                                    String rank = (String) optionalRank
                                            .getClass()
                                            .getMethod("get")
                                            .invoke(optionalRank);

                                    lore.add("§7Current Rank:");
                                    lore.add("§e" + rank);
                                    lore.add("§7Click to view ranks");
                                } else {
                                    lore.add("§7Unranked");
                                    lore.add("§7Play to earn ranks");
                                }
                            }
                        } catch (Throwable ignored) {
                            lore.add("§cRanks unavailable");
                        }
                    } else {
                        lore.add("§cRanks unavailable");
                    }
                }

                if (!lore.isEmpty()) {
                    meta.setLore(lore);
                }

                stack.setItemMeta(meta);
            }

            applyPlaceholders(session.player(), stack);

            if ("profile_picture".equalsIgnoreCase(item.id()) && stack.getType() == Material.PLAYER_HEAD) {
                applyProfilePortraitMode(stack);
            }

            // --------------------------------------------------
            // Slot placement
            // --------------------------------------------------
            if (item.isMultiSlot()) {
                for (int slot : item.slots()) {
                    inv.setItem(slot, stack.clone());
                }
            } else if (item.slot() != null) {
                inv.setItem(item.slot(), stack);
            }
        }
    }

    public static void renderTabs(MenuSession session) {
        if (session.menu().tabs().isEmpty()) return;

        Inventory inv = session.inventory();
        NexoIconResolver resolver = session.iconResolver();
        String currentPage = session.currentPage();

        for (MenuTabDefinition tab : session.menu().tabs().values()) {
            boolean active = tab.page().equalsIgnoreCase(currentPage);
            if (active) {
                // Hide the active tab button entirely (no glow/enchant, no item shown).
                inv.setItem(tab.slot(), new ItemStack(Material.AIR));
                continue;
            }

            ItemStack stack = resolver.resolve(tab.icon());
            if (stack == null) continue;
            inv.setItem(tab.slot(), stack);
        }
    }

    private static String profilePortraitModeRaw() {
        TridentMenu plugin = TridentMenu.get();
        if (plugin == null) {
            return "fancy_cmd";
        }
        return plugin.getConfig().getString("profile-portrait-mode", "fancy_cmd").trim().toLowerCase(Locale.ROOT);
    }

    private static int profileHeadFancyCmd() {
        Plugin p = Bukkit.getPluginManager().getPlugin("TridentProfile");
        if (p instanceof JavaPlugin jp) {
            return jp.getConfig().getInt("resource-pack.fancy-player-model.custom-model-data", 1);
        }
        return 1;
    }

    private static void applyFancyPlayerModelCustomModelData(ItemStack head, int cmd) {
        try {
            head.setData(
                    DataComponentTypes.CUSTOM_MODEL_DATA,
                    CustomModelData.customModelData().addFloat((float) cmd).build()
            );
        } catch (Throwable ignored) {
            if (head.getItemMeta() instanceof SkullMeta meta) {
                meta.setCustomModelData(cmd);
                head.setItemMeta(meta);
            }
        }
    }

    /** Same reflection pattern as {@code LeaderboardsGui} (ITEM_MODEL + NamespacedKey). */
    private static void applyItemModelKey(ItemStack item, NamespacedKey key) {
        try {
            Class<?> dataComponentTypesClass = Class.forName("io.papermc.paper.datacomponent.DataComponentTypes");
            Object itemModelType = dataComponentTypesClass.getField("ITEM_MODEL").get(null);
            for (Method m : item.getClass().getMethods()) {
                if ("setData".equals(m.getName()) && m.getParameterCount() == 2) {
                    m.invoke(item, itemModelType, key);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * See {@code config.yml profile-portrait-mode}: Fancy CMD (JNNGL), GUI Avatars item model, or vanilla head.
     */
    private static void applyProfilePortraitMode(ItemStack stack) {
        if (stack.getType() != Material.PLAYER_HEAD) {
            return;
        }
        String mode = profilePortraitModeRaw();
        if ("vanilla".equals(mode)) {
            stripCustomModelForVanillaSkull(stack);
            return;
        }
        if ("gui_avatars".equals(mode) || "gui-avatars".equals(mode)) {
            stripCustomModelForVanillaSkull(stack);
            try {
                stack.unsetData(DataComponentTypes.ITEM_MODEL);
            } catch (Throwable ignored) {
            }
            TridentMenu pl = TridentMenu.get();
            String modelStr = pl != null
                    ? pl.getConfig().getString("profile-gui-avatars-item-model", "minecraft:avatar")
                    : "minecraft:avatar";
            NamespacedKey model = NamespacedKey.fromString(modelStr);
            if (model != null) {
                applyItemModelKey(stack, model);
            }
            return;
        }
        /* fancy_cmd — JNNGL Fancy Player Models */
        try {
            stack.unsetData(DataComponentTypes.ITEM_MODEL);
        } catch (Throwable ignored) {
        }
        applyFancyPlayerModelCustomModelData(stack, profileHeadFancyCmd());
    }

    private static void stripCustomModelForVanillaSkull(ItemStack stack) {
        try {
            stack.unsetData(DataComponentTypes.CUSTOM_MODEL_DATA);
        } catch (Throwable ignored) {
        }
        if (stack.getItemMeta() instanceof SkullMeta sm) {
            sm.setCustomModelData(null);
            stack.setItemMeta(sm);
        }
    }

    private static String color(String s) {
        return s == null ? "" : s.replace("&", "§");
    }

    private static void applyPlaceholders(Player player, ItemStack stack) {
        if (player == null || stack == null) {
            return;
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return;
        }
        try {
            Class<?> papi = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Method setPlaceholders = papi.getMethod("setPlaceholders", Player.class, String.class);
            ItemMeta meta = stack.getItemMeta();
            if (meta == null) {
                return;
            }
            if (meta.hasDisplayName()) {
                String name = (String) setPlaceholders.invoke(null, player, meta.getDisplayName());
                meta.setDisplayName(name);
            }
            if (meta.hasLore()) {
                List<String> resolved = new ArrayList<>();
                for (String line : meta.getLore()) {
                    resolved.add((String) setPlaceholders.invoke(null, player, line));
                }
                meta.setLore(resolved);
            }
            stack.setItemMeta(meta);
        } catch (Throwable ignored) {
            // PlaceholderAPI optional at compile time
        }
    }

    private static void applyBaseText(MenuItemDefinition item, ItemStack stack) {
        if (stack == null) {
            return;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return;
        }
        if (item.name() != null && !item.name().isEmpty()) {
            meta.setDisplayName(color(item.name()));
        }
        if (item.lore() != null && !item.lore().isEmpty()) {
            List<String> lore = new ArrayList<>();
            item.lore().forEach(line -> lore.add(color(line)));
            meta.setLore(lore);
        }
        stack.setItemMeta(meta);
    }

}
