package me.mork.trident.menu.cosmetics;

import com.nexomc.nexo.api.NexoItems;
import me.mork.trident.menu.TridentMenu;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.StonecuttingRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CosmeticsWrapService {
    private static final boolean DEBUG_PREVIEW = true;

    private enum WrapCategory {
        SWORD("sword", EnumSet.of(
                Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD,
                Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD
        ), Material.IRON_SWORD),
        PICKAXE("pickaxe", EnumSet.of(
                Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE,
                Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE
        ), Material.IRON_PICKAXE),
        AXE("axe", EnumSet.of(
                Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE,
                Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE
        ), Material.IRON_AXE),
        HOE("hoe", EnumSet.of(
                Material.WOODEN_HOE, Material.STONE_HOE, Material.IRON_HOE,
                Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE
        ), Material.IRON_HOE),
        SHOVEL("shovel", EnumSet.of(
                Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL,
                Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL
        ), Material.IRON_SHOVEL),
        HELMET("helmet", EnumSet.of(
                Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.IRON_HELMET,
                Material.GOLDEN_HELMET, Material.DIAMOND_HELMET, Material.NETHERITE_HELMET
        ), Material.IRON_HELMET),
        CHESTPLATE("chestplate", EnumSet.of(
                Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.IRON_CHESTPLATE,
                Material.GOLDEN_CHESTPLATE, Material.DIAMOND_CHESTPLATE, Material.NETHERITE_CHESTPLATE
        ), Material.IRON_CHESTPLATE),
        LEGGINGS("leggings", EnumSet.of(
                Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.IRON_LEGGINGS,
                Material.GOLDEN_LEGGINGS, Material.DIAMOND_LEGGINGS, Material.NETHERITE_LEGGINGS
        ), Material.IRON_LEGGINGS),
        BOOTS("boots", EnumSet.of(
                Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS,
                Material.GOLDEN_BOOTS, Material.DIAMOND_BOOTS, Material.NETHERITE_BOOTS
        ), Material.IRON_BOOTS);

        private final String configKey;
        private final Set<Material> materials;
        private final Material previewMaterial;

        WrapCategory(String configKey, Set<Material> materials, Material previewMaterial) {
            this.configKey = configKey;
            this.materials = materials;
            this.previewMaterial = previewMaterial;
        }

        public String configKey() {
            return configKey;
        }

        public List<Material> asList() {
            return new ArrayList<>(materials);
        }
    }

    private record WrapRecipeData(String wrapId, WrapCategory category) {}
    private record WrapVisual(Material material, Integer modelId) {}

    private final TridentMenu plugin;
    private final Map<NamespacedKey, WrapRecipeData> recipes = new HashMap<>();
    private final List<NamespacedKey> registeredKeys = new ArrayList<>();
    private final NamespacedKey wrapIdTag;
    private final Map<UUID, String> selectedWrapByPlayer = new HashMap<>();
    private final Map<String, String> previewSignatureToWrapId = new HashMap<>();
    private final Map<String, WrapVisual> visualByWrapId = new HashMap<>();
    private final Set<UUID> activeStonecutterPlayers = ConcurrentHashMap.newKeySet();

    public CosmeticsWrapService(TridentMenu plugin) {
        this.plugin = plugin;
        this.wrapIdTag = new NamespacedKey(plugin, "hmc_wrap_id");
    }

    public void initialize() {
        plugin.saveResource("cosmetics-wraps.yml", false);
        registerRecipes();
    }

    public void reloadRecipes() {
        registerRecipes();
        debug("recipes_reloaded");
    }

    public void shutdown() {
        unregisterRecipes();
        selectedWrapByPlayer.clear();
        previewSignatureToWrapId.clear();
        visualByWrapId.clear();
        activeStonecutterPlayers.clear();
    }

    public void openStonecutter(Player player) {
        String title = color(resolveStonecutterTitle());
        InventoryView view = player.openStonecutter(player.getLocation(), true);
        if (view == null || view.getTopInventory().getType() != InventoryType.STONECUTTER) {
            Inventory fallback = Bukkit.createInventory(
                    new CosmeticsStonecutterHolder(this),
                    InventoryType.STONECUTTER,
                    title
            );
            player.openInventory(fallback);
        } else {
            try {
                view.setTitle(title);
            } catch (Throwable ignored) {
                Inventory fallback = Bukkit.createInventory(
                        new CosmeticsStonecutterHolder(this),
                        InventoryType.STONECUTTER,
                        title
                );
                player.openInventory(fallback);
            }
        }
        activeStonecutterPlayers.add(player.getUniqueId());
        debug("open_stonecutter session_started player=" + player.getName());
    }

    public void closeStonecutter(Player player) {
        activeStonecutterPlayers.remove(player.getUniqueId());
        selectedWrapByPlayer.remove(player.getUniqueId());
        debug("close_stonecutter session_ended player=" + player.getName());
    }

    public boolean isCosmeticsStonecutter(Player player, Inventory topInventory, String title) {
        if (topInventory == null || topInventory.getType() != InventoryType.STONECUTTER) {
            return false;
        }
        if (player != null && activeStonecutterPlayers.contains(player.getUniqueId())) {
            return true;
        }
        String plain = ChatColor.stripColor(title);
        return plain != null && plain.toLowerCase(Locale.ROOT).contains("cosmetics hub");
    }

    public void handleRecipeSelection(Player player, Inventory topInventory, ItemStack clickedRecipe) {
        if (topInventory == null || topInventory.getType() != InventoryType.STONECUTTER) {
            debug("recipe_click skipped_non_stonecutter player=" + player.getName());
            return;
        }

        String wrapId = resolveWrapIdFromResult(clickedRecipe);
        if (wrapId == null) {
            debug("recipe_click no_wrap_id player=" + player.getName());
            return;
        }

        selectedWrapByPlayer.put(player.getUniqueId(), wrapId);
        debug("recipe_click selected wrap=" + wrapId + " player=" + player.getName());
        Bukkit.getScheduler().runTask(plugin, () -> applyPreviewResult(player, topInventory, wrapId));
    }

    public void handleRecipeSelectionByKey(Player player, Inventory topInventory, NamespacedKey recipeKey) {
        if (topInventory == null || topInventory.getType() != InventoryType.STONECUTTER) {
            debug("recipe_select_event skipped_non_stonecutter player=" + player.getName());
            return;
        }
        if (recipeKey == null) {
            debug("recipe_select_event null_key player=" + player.getName());
            return;
        }

        WrapRecipeData data = recipes.get(recipeKey);
        if (data == null) {
            debug("recipe_select_event unknown_key=" + recipeKey + " player=" + player.getName());
            return;
        }

        selectedWrapByPlayer.put(player.getUniqueId(), data.wrapId());
        debug("recipe_select_event selected wrap=" + data.wrapId() + " player=" + player.getName());
        Bukkit.getScheduler().runTask(plugin, () -> applyPreviewResult(player, topInventory, data.wrapId()));
    }

    public void handlePreparedResult(Player player, InventoryView view, ItemStack result) {
        if (view == null || view.getType() != InventoryType.STONECUTTER) {
            return;
        }
        if (result == null || result.getType() == Material.AIR) {
            return;
        }

        String wrapId = resolveWrapIdFromResult(result);
        if (wrapId == null) {
            wrapId = previewSignatureToWrapId.get(buildPreviewSignature(result));
        }
        if (wrapId == null) {
            debug("prepare_result no_wrap_match player=" + player.getName());
            return;
        }

        selectedWrapByPlayer.put(player.getUniqueId(), wrapId);
        debug("prepare_result selected wrap=" + wrapId + " player=" + player.getName());
    }

    public void handleRecipeSelectionFromView(Player player, InventoryView view) {
        if (view == null || view.getType() != InventoryType.STONECUTTER) {
            debug("view_select skipped_non_stonecutter_view player=" + player.getName());
            return;
        }

        Inventory top = view.getTopInventory();
        if (top == null || top.getType() != InventoryType.STONECUTTER) {
            debug("view_select invalid_top_inventory player=" + player.getName());
            return;
        }

        Integer index = null;
        List<?> recipes = null;

        try {
            var indexMethod = view.getClass().getMethod("getSelectedRecipeIndex");
            Object idx = indexMethod.invoke(view);
            if (idx instanceof Integer i) {
                index = i;
            }
        } catch (Throwable ignored) {
            // Fallback below.
        }

        try {
            var recipesMethod = view.getClass().getMethod("getRecipes");
            Object r = recipesMethod.invoke(view);
            if (r instanceof List<?> list) {
                recipes = list;
            }
        } catch (Throwable ignored) {
            // Fallback below.
        }

        if (index == null || recipes == null) {
            debug("view_select methods_unavailable viewClass=" + view.getClass().getName() + " player=" + player.getName());
            return;
        }

        if (index < 0 || index >= recipes.size()) {
            debug("view_select no_recipe_selected index=" + index + " recipes=" + recipes.size() + " player=" + player.getName());
            return;
        }

        Object rawRecipe = recipes.get(index);
        if (!(rawRecipe instanceof StonecuttingRecipe recipe)) {
            debug("view_select recipe_type_unexpected type=" + (rawRecipe == null ? "null" : rawRecipe.getClass().getName()) + " player=" + player.getName());
            return;
        }

        handleRecipeSelectionByKey(player, top, recipe.getKey());
    }

    public void handleInputChanged(Player player, Inventory topInventory) {
        selectedWrapByPlayer.remove(player.getUniqueId());
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (topInventory == null || topInventory.getType() != InventoryType.STONECUTTER) {
                debug("input_changed skipped_non_stonecutter player=" + player.getName());
                return;
            }
            ItemStack input = topInventory.getItem(0);
            if (input == null || input.getType() == Material.AIR) {
                topInventory.setItem(1, null);
                debug("input_changed empty player=" + player.getName());
                return;
            }
            topInventory.setItem(1, null);
            debug("input_changed waiting_for_wrap_selection material=" + input.getType() + " player=" + player.getName());
        });
    }

    public void handleResultClick(Player player, Inventory topInventory, ItemStack selectedResult) {
        if (topInventory == null || topInventory.getType() != InventoryType.STONECUTTER) {
            debug("result_click skipped_non_stonecutter player=" + player.getName());
            return;
        }
        debug("result_click entered player=" + player.getName());
        debug("result_click payload_result=" + describeItem(selectedResult));
        debug("result_click top_slot1=" + describeItem(topInventory.getItem(1)));

        if (!isHmcWrapsEnabled()) {
            player.sendMessage("§cHMCWraps is not available.");
            debug("result_click hmcwraps_not_enabled");
            return;
        }

        String wrapId = selectedWrapByPlayer.get(player.getUniqueId());
        if (wrapId == null) {
            wrapId = resolveWrapIdFromResult(selectedResult);
        }
        if (wrapId == null) {
            ItemStack slotResult = topInventory.getItem(1);
            wrapId = resolveWrapIdFromResult(slotResult);
            if (wrapId != null) {
                debug("result_click inferred_wrap_from_top_slot_result wrap=" + wrapId + " player=" + player.getName());
            }
        }
        if (wrapId == null && selectedResult != null && selectedResult.getType() != Material.AIR) {
            wrapId = previewSignatureToWrapId.get(buildPreviewSignature(selectedResult));
            if (wrapId != null) {
                debug("result_click inferred_wrap_from_result_signature wrap=" + wrapId + " player=" + player.getName());
            }
        }
        if (wrapId == null) {
            ItemStack slotResult = topInventory.getItem(1);
            if (slotResult != null && slotResult.getType() != Material.AIR) {
                wrapId = previewSignatureToWrapId.get(buildPreviewSignature(slotResult));
                if (wrapId != null) {
                    debug("result_click inferred_wrap_from_top_slot_signature wrap=" + wrapId + " player=" + player.getName());
                }
            }
        }
        if (wrapId == null) {
            player.sendMessage("§7Select a wrap recipe first.");
            debug("result_click no_selected_wrap player=" + player.getName());
            return;
        }
        final String selectedWrapId = wrapId;

        WrapRecipeData data = recipes.values().stream()
                .filter(v -> v.wrapId().equalsIgnoreCase(selectedWrapId))
                .findFirst()
                .orElse(null);
        if (data == null) {
            debug("result_click wrap_not_registered wrap=" + selectedWrapId);
            return;
        }

        ItemStack input = topInventory.getItem(0);
        if (input == null || input.getType() == Material.AIR) {
            player.sendMessage("§7Put an item in the left slot first.");
            debug("result_click no_input player=" + player.getName());
            return;
        }

        WrapCategory inputCategory = categoryFor(input.getType());
        if (inputCategory == null || inputCategory != data.category()) {
            player.sendMessage("§cThat wrap category does not match this item.");
            debug("result_click category_mismatch input=" + input.getType() + " wrap=" + selectedWrapId + " expected=" + data.category());
            return;
        }

        ItemStack single = input.clone();
        single.setAmount(1);

        ItemStack wrapped = applyWrap(player, single, selectedWrapId, true);
        if (wrapped == null) {
            player.sendMessage("§cFailed to apply that wrap.");
            debug("result_click apply_wrap_null wrap=" + selectedWrapId + " input=" + input.getType());
            return;
        }

        ItemStack remaining = input.clone();
        remaining.setAmount(input.getAmount() - 1);
        topInventory.setItem(0, remaining.getAmount() > 0 ? remaining : null);

        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(wrapped);
        if (!leftovers.isEmpty()) {
            leftovers.values().forEach(item ->
                    player.getWorld().dropItemNaturally(player.getLocation(), item)
            );
        }
        Bukkit.getScheduler().runTask(plugin, () -> applyPreviewResult(player, topInventory, selectedWrapId));
        debug("result_click success wrap=" + selectedWrapId + " player=" + player.getName());
        player.updateInventory();
    }

    private void applyPreviewResult(Player player, Inventory topInventory, String wrapId) {
        if (topInventory == null || topInventory.getType() != InventoryType.STONECUTTER) {
            debug("preview skipped_non_stonecutter player=" + player.getName());
            return;
        }
        debug("preview entered wrap=" + wrapId + " player=" + player.getName());

        ItemStack input = topInventory.getItem(0);
        if (input == null || input.getType() == Material.AIR) {
            topInventory.setItem(1, null);
            debug("preview cleared_no_input player=" + player.getName());
            return;
        }

        WrapCategory inputCategory = categoryFor(input.getType());
        WrapRecipeData data = recipes.values().stream()
                .filter(v -> v.wrapId().equalsIgnoreCase(wrapId))
                .findFirst()
                .orElse(null);

        if (inputCategory == null || data == null || inputCategory != data.category()) {
            topInventory.setItem(1, null);
            debug("preview blocked input=" + input.getType() + " wrap=" + wrapId + " category=" + inputCategory + " hasData=" + (data != null));
            return;
        }

        ItemStack preview = input.clone();
        preview.setAmount(1);
        ItemStack wrappedPreview = applyWrap(player, preview, wrapId, false);
        if (wrappedPreview == null) {
            topInventory.setItem(1, null);
            debug("preview apply_wrap_null wrap=" + wrapId + " input=" + input.getType());
            return;
        }

        wrappedPreview = applyVisualPreview(wrappedPreview, wrapId);

        tagResultWithWrapId(wrappedPreview, wrapId);
        topInventory.setItem(1, wrappedPreview);
        debug("preview ready wrap=" + wrapId + " input=" + input.getType() + " player=" + player.getName());
    }

    private void registerRecipes() {
        unregisterRecipes();
        previewSignatureToWrapId.clear();

        Map<WrapCategory, List<String>> configIds = loadConfiguredWraps();
        Map<String, WrapVisual> visuals = loadWrapVisualsFromHmcFiles();
        visualByWrapId.clear();
        visualByWrapId.putAll(visuals);
        int counter = 0;

        for (Map.Entry<WrapCategory, List<String>> entry : configIds.entrySet()) {
            WrapCategory category = entry.getKey();
            for (String wrapId : entry.getValue()) {
                if (wrapId == null || wrapId.isBlank()) continue;

                NamespacedKey key = new NamespacedKey(
                        plugin,
                        "cosmetics_wrap_" + category.name().toLowerCase(Locale.ROOT) + "_" + counter++
                );

                WrapVisual visual = visualByWrapId.get(wrapId.toLowerCase(Locale.ROOT));
                ItemStack preview = new ItemStack(
                        visual != null ? visual.material() : category.previewMaterial
                );

                ItemStack nexoPreview = createRecipePreviewFromNexo(wrapId);
                if (nexoPreview != null && nexoPreview.getType() != Material.AIR) {
                    preview = nexoPreview;
                } else {
                    ItemStack hmcPreview = createRecipePreviewFromHmcWrap(wrapId, category);
                    if (hmcPreview != null && hmcPreview.getType() != Material.AIR) {
                        preview = hmcPreview;
                    }
                }

                ItemMeta meta = preview.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName("§bWrap: §f" + wrapId);
                    meta.setLore(List.of("§7Click result to apply this wrap"));
                    if (visual != null && visual.modelId() != null) {
                        meta.setCustomModelData(visual.modelId());
                    }
                    meta.getPersistentDataContainer().set(
                            wrapIdTag,
                            PersistentDataType.STRING,
                            wrapId.toLowerCase(Locale.ROOT)
                    );
                    preview.setItemMeta(meta);
                }

                StonecuttingRecipe recipe = new StonecuttingRecipe(
                        key,
                        preview,
                        new RecipeChoice.MaterialChoice(category.asList())
                );
                Bukkit.addRecipe(recipe);
                recipes.put(key, new WrapRecipeData(wrapId, category));
                previewSignatureToWrapId.put(buildPreviewSignature(preview), wrapId.toLowerCase(Locale.ROOT));
                registeredKeys.add(key);
            }
        }
    }

    private void unregisterRecipes() {
        for (NamespacedKey key : registeredKeys) {
            Bukkit.removeRecipe(key);
        }
        registeredKeys.clear();
        recipes.clear();
    }

    private Map<WrapCategory, List<String>> loadConfiguredWraps() {
        File file = new File(plugin.getDataFolder(), "cosmetics-wraps.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        Map<WrapCategory, List<String>> result = new HashMap<>();
        for (WrapCategory category : WrapCategory.values()) {
            List<String> ids = config.getStringList("wraps." + category.configKey()).stream()
                    .map(id -> id.toLowerCase(Locale.ROOT))
                    .toList();
            result.put(category, ids);
        }

        if (result.values().stream().allMatch(List::isEmpty)) {
            List<String> discovered = discoverWrapIds();
            for (WrapCategory category : WrapCategory.values()) {
                String match = category.configKey();
                result.put(
                        category,
                        discovered.stream().filter(id -> id.contains(match)).toList()
                );
            }
        }

        return result;
    }

    private List<String> discoverWrapIds() {
        Plugin hmc = Bukkit.getPluginManager().getPlugin("HMCWraps");
        if (hmc == null || !hmc.isEnabled()) {
            return List.of();
        }

        Map<?, ?> wrapsMap = resolveWrapsMap(hmc);
        if (wrapsMap == null) {
            return List.of();
        }

        List<String> ids = new ArrayList<>();
        for (Object key : wrapsMap.keySet()) {
            if (key != null) {
                ids.add(key.toString().toLowerCase(Locale.ROOT));
            }
        }
        return ids;
    }

    private Map<String, WrapVisual> loadWrapVisualsFromHmcFiles() {
        Map<String, WrapVisual> visuals = new HashMap<>();

        File wrapsDir = new File(
                new File(plugin.getDataFolder().getParentFile(), "HMCWraps"),
                "wraps"
        );
        if (!wrapsDir.isDirectory()) {
            return visuals;
        }

        List<File> files = new ArrayList<>();
        collectYamlFiles(wrapsDir, files, 0);

        for (File file : files) {
            FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            var items = cfg.getConfigurationSection("items");
            if (items == null) continue;

            for (String materialKey : items.getKeys(false)) {
                Material material = Material.matchMaterial(materialKey);
                if (material == null) continue;

                var wrapsSection = items.getConfigurationSection(materialKey + ".wraps");
                if (wrapsSection == null) continue;

                for (String wrapId : wrapsSection.getKeys(false)) {
                    int cmd = wrapsSection.getInt(wrapId + ".id", -1);
                    visuals.put(
                            wrapId.toLowerCase(Locale.ROOT),
                            new WrapVisual(material, cmd >= 0 ? cmd : null)
                    );
                }
            }
        }

        return visuals;
    }

    private void collectYamlFiles(File dir, List<File> out, int depth) {
        if (depth > 10) return;
        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                collectYamlFiles(file, out, depth + 1);
                continue;
            }
            String name = file.getName().toLowerCase(Locale.ROOT);
            if (name.endsWith(".yml") || name.endsWith(".yaml")) {
                out.add(file);
            }
        }
    }

    private ItemStack applyWrap(Player player, ItemStack input, String wrapId, boolean returnPreviousWrapItem) {
        Plugin hmc = Bukkit.getPluginManager().getPlugin("HMCWraps");
        if (hmc == null || !hmc.isEnabled()) {
            return null;
        }

        try {
            Map<?, ?> wrapsMap = resolveWrapsMap(hmc);
            if (wrapsMap == null) {
                return null;
            }

            Object wrap = resolveWrapById(wrapsMap, wrapId);
            if (wrap == null) {
                return null;
            }

            Object wrapper = hmc.getClass().getMethod("getWrapper").invoke(hmc);
            Method setWrap = findSetWrapMethod(wrapper);
            if (setWrap == null) {
                return null;
            }

            Object wrapped;
            if (setWrap.getParameterCount() == 5) {
                wrapped = setWrap.invoke(wrapper, wrap, input, false, player, returnPreviousWrapItem);
            } else {
                wrapped = setWrap.invoke(wrapper, wrap, input, false, player);
            }
            return wrapped instanceof ItemStack item ? item : null;
        } catch (Throwable t) {
            plugin.getLogger().warning("[TridentMenu] Failed applying HMCWraps wrap '" + wrapId + "': " + t.getMessage());
            return null;
        }
    }

    private Object resolveWrapById(Map<?, ?> wrapsMap, String wrapId) {
        Object exact = wrapsMap.get(wrapId);
        if (exact != null) return exact;

        for (Map.Entry<?, ?> entry : wrapsMap.entrySet()) {
            if (entry.getKey() != null && wrapId.equalsIgnoreCase(entry.getKey().toString())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String resolveWrapIdFromResult(ItemStack selectedResult) {
        if (selectedResult == null || selectedResult.getType() == Material.AIR) {
            return null;
        }
        ItemMeta meta = selectedResult.getItemMeta();
        if (meta == null) {
            return null;
        }
        String wrapId = meta.getPersistentDataContainer().get(wrapIdTag, PersistentDataType.STRING);
        if (wrapId != null && !wrapId.isBlank()) {
            return wrapId.toLowerCase(Locale.ROOT);
        }

        if (meta.hasDisplayName()) {
            String clean = ChatColor.stripColor(meta.getDisplayName());
            if (clean != null) {
                String normalized = clean.trim();
                if (normalized.toLowerCase(Locale.ROOT).startsWith("wrap:")) {
                    String parsed = normalized.substring(5).trim();
                    if (!parsed.isEmpty()) {
                        return parsed.toLowerCase(Locale.ROOT);
                    }
                }
            }
        }

        return null;
    }

    private void tagResultWithWrapId(ItemStack item, String wrapId) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(
                wrapIdTag,
                PersistentDataType.STRING,
                wrapId.toLowerCase(Locale.ROOT)
        );
        item.setItemMeta(meta);
    }

    private String buildPreviewSignature(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return "air";
        ItemMeta meta = item.getItemMeta();
        String name = "";
        int cmd = -1;
        if (meta != null) {
            name = meta.hasDisplayName() ? ChatColor.stripColor(meta.getDisplayName()) : "";
            cmd = meta.hasCustomModelData() ? meta.getCustomModelData() : -1;
        }
        return item.getType().name() + "|" + cmd + "|" + (name == null ? "" : name.toLowerCase(Locale.ROOT));
    }

    private ItemStack applyVisualPreview(ItemStack item, String wrapId) {
        WrapVisual visual = visualByWrapId.get(wrapId.toLowerCase(Locale.ROOT));
        if (visual == null) return item;

        ItemStack out = item.clone();
        if (visual.material() != null && out.getType() != visual.material()) {
            out.setType(visual.material());
        }

        ItemMeta meta = out.getItemMeta();
        if (meta != null && visual.modelId() != null) {
            meta.setCustomModelData(visual.modelId());
            out.setItemMeta(meta);
        }
        return out;
    }

    private Method findSetWrapMethod(Object wrapper) {
        for (Method method : wrapper.getClass().getMethods()) {
            if (!method.getName().equals("setWrap")) continue;
            if (method.getParameterCount() != 4 && method.getParameterCount() != 5) continue;
            Class<?>[] params = method.getParameterTypes();
            if (params[1] != ItemStack.class) continue;
            if (params[2] != boolean.class) continue;
            if (params[3] != Player.class) continue;
            if (method.getParameterCount() == 5 && params[4] != boolean.class) continue;
            return method;
        }
        return null;
    }

    private Map<?, ?> resolveWrapsMap(Plugin hmc) {
        try {
            Object wrapsObject = hmc.getClass().getMethod("getWraps").invoke(hmc);
            if (wrapsObject instanceof Map<?, ?> wrapsMap) {
                return wrapsMap;
            }
        } catch (Throwable ignored) {
            // Try newer API shape below.
        }

        try {
            Object loader = hmc.getClass().getMethod("getWrapsLoader").invoke(hmc);
            if (loader == null) return null;
            Object wrapsObject = loader.getClass().getMethod("getWraps").invoke(loader);
            if (wrapsObject instanceof Map<?, ?> wrapsMap) {
                return wrapsMap;
            }
        } catch (Throwable ignored) {
            return null;
        }

        return null;
    }

    private ItemStack createRecipePreviewFromHmcWrap(String wrapId, WrapCategory category) {
        Plugin hmc = Bukkit.getPluginManager().getPlugin("HMCWraps");
        if (hmc == null || !hmc.isEnabled()) return null;

        try {
            Map<?, ?> wrapsMap = resolveWrapsMap(hmc);
            if (wrapsMap == null) return null;

            Object wrap = resolveWrapById(wrapsMap, wrapId);
            if (wrap == null) return null;

            Method toPermissionItem = null;
            for (Method method : wrap.getClass().getMethods()) {
                if (!method.getName().equals("toPermissionItem")) continue;
                if (method.getParameterCount() != 3) continue;
                Class<?>[] params = method.getParameterTypes();
                if (params[1] != Material.class) continue;
                if (params[2] != Player.class) continue;
                toPermissionItem = method;
                break;
            }
            if (toPermissionItem == null) return null;

            Object out = toPermissionItem.invoke(wrap, hmc, category.previewMaterial, null);
            return out instanceof ItemStack item ? item : null;
        } catch (Throwable t) {
            debug("hmc_preview_failed wrap=" + wrapId + " reason=" + t.getClass().getSimpleName());
            return null;
        }
    }

    private ItemStack createRecipePreviewFromNexo(String wrapId) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Nexo")) {
            return null;
        }
        try {
            var item = NexoItems.itemFromId(wrapId);
            if (item == null) {
                return null;
            }
            return item.build();
        } catch (Throwable t) {
            debug("nexo_preview_failed wrap=" + wrapId + " reason=" + t.getClass().getSimpleName());
            return null;
        }
    }

    private boolean isHmcWrapsEnabled() {
        Plugin hmc = Bukkit.getPluginManager().getPlugin("HMCWraps");
        return hmc != null && hmc.isEnabled();
    }

    private WrapCategory categoryFor(Material material) {
        for (WrapCategory category : WrapCategory.values()) {
            if (category.materials.contains(material)) return category;
        }
        return null;
    }

    private void debug(String message) {
        if (!DEBUG_PREVIEW) return;
        plugin.getLogger().warning("[TridentMenu][CosmeticsDebug] " + message);
    }

    private String describeItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return "AIR";
        ItemMeta meta = item.getItemMeta();
        String name = meta != null && meta.hasDisplayName() ? ChatColor.stripColor(meta.getDisplayName()) : "";
        int cmd = meta != null && meta.hasCustomModelData() ? meta.getCustomModelData() : -1;
        return item.getType() + " cmd=" + cmd + " name=" + (name == null ? "" : name);
    }

    private String resolveStonecutterTitle() {
        File profileMenuFile = new File(
                new File(plugin.getDataFolder(), "menus"),
                "profile.yml"
        );

        if (!profileMenuFile.exists()) {
            return "Cosmetics Hub";
        }

        FileConfiguration profileConfig = YamlConfiguration.loadConfiguration(profileMenuFile);
        String configuredTitle = profileConfig.getString("stonecutter.title");
        if (configuredTitle == null || configuredTitle.isBlank()) {
            // Backward compatibility for earlier config shape.
            configuredTitle = profileConfig.getString("menu.stonecutter_title");
        }
        if (configuredTitle == null || configuredTitle.isBlank()) {
            return "Cosmetics Hub";
        }

        return configuredTitle;
    }

    private String color(String input) {
        return input == null ? "" : input.replace("&", "§");
    }
}
