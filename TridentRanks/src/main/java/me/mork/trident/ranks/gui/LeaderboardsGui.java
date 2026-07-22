package me.mork.trident.ranks.gui;

import me.clip.placeholderapi.PlaceholderAPI;
import me.mork.trident.ranks.config.Configs;
import me.mork.trident.ranks.service.ConfirmService;
import me.mork.trident.ranks.service.RankService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import java.lang.reflect.Method;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class LeaderboardsGui {
    private static final int PREVIOUS_SLOT = 27;
    private static final int NEXT_SLOT = 35;
    private static final int[] PREVIOUS_FILLER_SLOTS = {18, 36};
    private static final int[] NEXT_FILLER_SLOTS = {26, 44};
    private static final Set<Integer> HEAD_SLOTS = Set.of(11, 13, 15, 38, 40, 42);
    private static final int[] TOP_PANEL_HEAD_SLOTS = {11, 13, 15};
    private static final TrophySlots TOP_PANEL_TROPHY_SLOTS = new TrophySlots(20, 22, 24);
    private static final int[] BOTTOM_HEAD_SLOTS = {38, 40, 42};
    private static final TrophySlots BOTTOM_PANEL_TROPHY_SLOTS = new TrophySlots(47, 49, 51);
    private static final int PAGE3_TOP_PANEL_TOP1_HEAD_SLOT = 13;
    private static final int PAGE3_TOP_PANEL_TOP1_ICON_SLOT = 22;
    private static final int PAGE3_BOTTOM_PANEL_TOP1_HEAD_SLOT = 40;
    private static final int PAGE3_BOTTOM_PANEL_TOP1_ICON_SLOT = 49;
    private static final NamespacedKey POS_KEY = NamespacedKey.fromString("tridentranks:leaderboard_pos");
    private static final NamespacedKey PANEL_KEY = NamespacedKey.fromString("tridentranks:leaderboard_panel");

    private final Configs configs;
    private final RankService rankService;
    private final ConfirmService confirms;
    private PlayerRanksGui playerRanksGui;
    private boolean papiMissingLogged;

    public LeaderboardsGui(Configs configs, RankService rankService, ConfirmService confirms) {
        this.configs = configs;
        this.rankService = rankService;
        this.confirms = confirms;
    }

    public void setPlayerRanksGui(PlayerRanksGui playerRanksGui) {
        this.playerRanksGui = playerRanksGui;
    }

    public void open(Player p) {
        open(p, 1);
    }

    public void open(Player p, int pageIndex) {
        int safePage = Math.max(1, Math.min(3, pageIndex));
        Inventory inv = Bukkit.createInventory(p, 54, title(safePage));
        inv.setItem(0, icon(p, Material.ARROW, "§aBack", "§8nexo=" + configs.gui().back()));
        inv.setItem(8, icon(p, Material.BARRIER, "§cExit", "§8nexo=" + configs.gui().exit()));

        ItemStack previous = buildNavigationButton("long_left_button", PREVIOUS_SLOT, Material.ARROW);
        inv.setItem(PREVIOUS_SLOT, previous);
        setLongButtonFillers(inv, previous, PREVIOUS_FILLER_SLOTS);

        ItemStack next = buildNavigationButton("long_right_button", NEXT_SLOT, Material.ARROW);
        inv.setItem(NEXT_SLOT, next);
        setLongButtonFillers(inv, next, NEXT_FILLER_SLOTS);

        Configs.LeaderboardPageConfig pageConfig = configs.gui().leaderboardsPages().get(safePage);
        if (pageConfig != null) {
            renderPanel(inv, p, pageConfig.left(), true, safePage);
            renderPanel(inv, p, pageConfig.right(), false, safePage);
        }

        p.openInventory(inv);
    }

    public boolean isTitle(String title) {
        return parseStateFromTitle(title) != null;
    }

    public Integer parseStateFromTitle(String title) {
        if (title == null) {
            return null;
        }
        int marker = title.indexOf("§0|");
        if (marker < 0) {
            return null;
        }
        String encoded = title.substring(marker + 3);
        String[] parts = encoded.split("\\|");
        if (parts.length != 2 || !"LEADERBOARDS".equals(parts[0])) {
            return null;
        }
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public String getLeaderboardsTitleGlyph(int pageIndex) {
        String glyph = configs.gui().leaderboardsTitleGlyphForPage(pageIndex + 1);
        return glyph == null ? "" : glyph.replace('&', '§');
    }

    private String title(int page) {
        String glyph = getLeaderboardsTitleGlyph(page - 1);
        String text = configs.gui().leaderboardsTitle();
        String visibleTitle = glyph + (text == null ? "LEADERBOARDS" : text).replace('&', '§');
        return visibleTitle + "§0|LEADERBOARDS|" + page;
    }

    private void renderPanel(Inventory inv, Player viewer, Configs.LeaderboardPanelConfig panel, boolean topPanel, int page) {
        int[] headSlots = topPanel ? TOP_PANEL_HEAD_SLOTS : BOTTOM_HEAD_SLOTS;
        TrophySlots trophySlots = topPanel ? TOP_PANEL_TROPHY_SLOTS : BOTTOM_PANEL_TROPHY_SLOTS;

        int limit = Math.max(1, Math.min(3, panel.limit()));
        if (limit == 1) {
            int top1HeadSlot = headSlots[1];
            int top1SingleIconSlot = trophySlots.top1();
            if (page == 3) {
                top1HeadSlot = topPanel ? PAGE3_TOP_PANEL_TOP1_HEAD_SLOT : PAGE3_BOTTOM_PANEL_TOP1_HEAD_SLOT;
                top1SingleIconSlot = topPanel ? PAGE3_TOP_PANEL_TOP1_ICON_SLOT : PAGE3_BOTTOM_PANEL_TOP1_ICON_SLOT;
            }
            ItemStack headItem = head(viewer, panel, 1);
            setSlot(inv, top1HeadSlot, headItem, panel.name(), "head", page);
            setSlot(inv, top1SingleIconSlot, rankIcon(viewer, 1), panel.name(), "icon", page);
            return;
        }

        setSlot(inv, headSlots[0], head(viewer, panel, 3), panel.name(), "head", page);
        setSlot(inv, headSlots[1], head(viewer, panel, 1), panel.name(), "head", page);
        setSlot(inv, headSlots[2], head(viewer, panel, 2), panel.name(), "head", page);

        setSlot(inv, trophySlots.top3(), rankIcon(viewer, 3), panel.name(), "icon", page);
        setSlot(inv, trophySlots.top1(), rankIcon(viewer, 1), panel.name(), "icon", page);
        setSlot(inv, trophySlots.top2(), rankIcon(viewer, 2), panel.name(), "icon", page);
    }

    private ItemStack rankIcon(Player viewer, int position) {
        String nexoId = switch (position) {
            case 1 -> "rank_1st_olympian_icon";
            case 2 -> "rank_2nd_pantheon_icon";
            default -> "rank_3rd_titan_icon";
        };
        return RankGuiItemFactory.icon(viewer, Material.PAPER, "§e#" + position, "§8nexo=" + nexoId);
    }


    private ItemStack head(Player viewer, Configs.LeaderboardPanelConfig panel, int pos) {
        String unresolvedNamePlaceholder = panel.topNamePlaceholder().replace("{n}", String.valueOf(pos));
        String unresolvedValuePlaceholder = panel.topValuePlaceholder().replace("{n}", String.valueOf(pos));
        String name = resolvePlaceholder(viewer, unresolvedNamePlaceholder);
        String value = resolvePlaceholder(viewer, unresolvedValuePlaceholder);

        boolean unresolvedName = isUnresolved(name, unresolvedNamePlaceholder);
        boolean unresolvedValue = isUnresolved(value, unresolvedValuePlaceholder);
        debugPanel(viewer, panel, pos, unresolvedNamePlaceholder, unresolvedValuePlaceholder, name, value, unresolvedName, unresolvedValue);

        if (unresolvedName) {
            ItemStack noData = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) noData.getItemMeta();
            if (meta == null) {
                return noData;
            }
            meta.setDisplayName("§7No data");
            List<String> noDataLore = new ArrayList<>();
            noDataLore.add("§7No data for " + panel.name());
            if (configs.gui().leaderboardsDebug()) {
                noDataLore.add("§8name_raw=" + unresolvedNamePlaceholder);
                noDataLore.add("§8name_resolved=" + safeDebugValue(name));
                noDataLore.add("§8value_raw=" + unresolvedValuePlaceholder);
                noDataLore.add("§8value_resolved=" + safeDebugValue(value));
            }
            meta.setLore(noDataLore);
            applyHeadInteractionMeta(meta, panel.name(), pos);
            noData.setItemMeta(meta);
            return noData;
        }

        String safeValue = unresolvedValue ? "N/A" : value;
        return createLeaderboardHead(name, panel.name(), safeValue, pos);
    }


    private ItemStack createLeaderboardHead(String playerName, String panelName, String value, int pos) {
        ItemStack head = buildLeaderboardHeadBase(playerName, pos);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta == null) {
            return head;
        }
        meta.setDisplayName("§f" + playerName);
        meta.setLore(buildLore(panelName, playerName, value, pos));
        applyHeadInteractionMeta(meta, panelName, pos);
        head.setItemMeta(meta);

        return head;
    }

    private ItemStack buildLeaderboardHeadBase(String playerNameOrUuid, int rankPosition) {
        OfflinePlayer off = Bukkit.getOfflinePlayerIfCached(playerNameOrUuid);
        if (off == null) {
            off = Bukkit.getOfflinePlayer(playerNameOrUuid);
        }

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta == null) {
            return head;
        }

        if (off != null) {
            meta.setOwningPlayer(off);
        }
        head.setItemMeta(meta);

        String provider = configs.gui().leaderboardsHeadsProvider().trim().toLowerCase(Locale.ROOT);

        if ("vanilla".equals(provider)) {
            return head;
        }

        if ("gui_avatars".equals(provider)) {
            String modelId = rankPosition == 1
                    ? configs.gui().leaderboardsHeadsGuiAvatarsRank1Model()
                    : configs.gui().leaderboardsHeadsGuiAvatarsOtherModel();
            applyItemModelIfPresent(head, modelId);
            return head;
        }

        if ("nexo".equals(provider)) {
            if (!Bukkit.getPluginManager().isPluginEnabled("Nexo")) {
                return head;
            }
            applyItemModelIfPresent(head, configs.gui().leaderboardsHeadsNexoModel());
            return head;
        }

        return head;
    }

    private void applyItemModelIfPresent(ItemStack head, String configuredModel) {
        if (configuredModel == null || configuredModel.isBlank()) {
            return;
        }
        try {
            NamespacedKey key = NamespacedKey.fromString(configuredModel.trim());
            if (key == null) {
                return;
            }
            applyItemModelDataComponent(head, key);
        } catch (Throwable ignored) {
            // Keep vanilla head as fallback.
        }
    }

    private void applyItemModelDataComponent(ItemStack item, NamespacedKey itemModelKey) {
        try {
            Class<?> dataComponentTypesClass = Class.forName("io.papermc.paper.datacomponent.DataComponentTypes");
            Object itemModelType = dataComponentTypesClass.getField("ITEM_MODEL").get(null);
            Method setData = findSetDataMethod(item.getClass());
            if (setData == null) {
                return;
            }

            setData.invoke(item, itemModelType, itemModelKey);
        } catch (Throwable ignored) {
            // Keep vanilla head as fallback.
        }
    }

    private Method findSetDataMethod(Class<?> itemStackClass) {
        for (Method method : itemStackClass.getMethods()) {
            if ("setData".equals(method.getName()) && method.getParameterCount() == 2) {
                return method;
            }
        }
        return null;
    }


    private List<String> buildLore(String panelName, String name, String value, int pos) {
        List<String> template = switch (pos) {
            case 1 -> configs.gui().leaderboardsPanelLoreTop1();
            case 2 -> configs.gui().leaderboardsPanelLoreTop2();
            default -> configs.gui().leaderboardsPanelLoreTop3();
        };

        List<String> lore = new ArrayList<>();
        for (String line : template) {
            lore.add(line
                    .replace('&', '§')
                    .replace("{panel}", panelName)
                    .replace("{name}", name)
                    .replace("{value}", value)
                    .replace("{position}", String.valueOf(pos))
            );
        }
        return lore;
    }

    private String resolvePlaceholder(Player viewer, String placeholder) {
        if (placeholder == null || placeholder.isBlank()) {
            return "";
        }
        boolean papiEnabled = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
        if (!papiEnabled || !configs.general().hooksUsePlaceholderApi()) {
            if (!papiMissingLogged) {
                papiMissingLogged = true;
                Bukkit.getLogger().warning("[TridentRanks] PlaceholderAPI missing/disabled for leaderboards GUI; using N/A values.");
            }
            return "N/A";
        }
        try {
            return PlaceholderAPI.setPlaceholders(viewer, placeholder);
        } catch (Throwable throwable) {
            return placeholder;
        }
    }

    private boolean isUnresolved(String value, String unresolvedPlaceholder) {
        if (value == null) {
            return true;
        }
        String trimmed = value.trim();
        if (trimmed.isBlank()) {
            return true;
        }
        if (trimmed.equalsIgnoreCase("none") || trimmed.equalsIgnoreCase("n/a")) {
            return true;
        }
        return trimmed.contains("%") || Objects.equals(trimmed, unresolvedPlaceholder);
    }


    private void setSlot(Inventory inv, int slot, ItemStack item, String panelName, String itemType, int page) {
        ItemStack existing = inv.getItem(slot);
        if (existing != null && existing.getType() != Material.AIR && configs.gui().leaderboardsDebug()) {
            Bukkit.getLogger().warning("[TridentRanks] Leaderboards GUI overwrite: page=" + page + ", panel=" + panelName + ", type=" + itemType + ", slot=" + slot + ", existing=" + existing.getType());
        }
        inv.setItem(slot, item);
        if (configs.gui().leaderboardsDebug()) {
            Bukkit.getLogger().info("[TridentRanks] Leaderboards GUI write: page=" + page + ", panel=" + panelName + ", type=" + itemType + ", slot=" + slot);
        }
    }

    private void debugPanel(Player viewer,
                            Configs.LeaderboardPanelConfig panel,
                            int pos,
                            String rawNamePlaceholder,
                            String rawValuePlaceholder,
                            String resolvedName,
                            String resolvedValue,
                            boolean unresolvedName,
                            boolean unresolvedValue) {
        if (!configs.gui().leaderboardsDebug()) {
            return;
        }
        boolean papiPresent = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
        Bukkit.getLogger().info("[TridentRanks] Page3 leaderboard debug panel=" + panel.name()
                + ", pos=" + pos
                + ", viewer=" + viewer.getName()
                + ", papiPresent=" + papiPresent
                + ", nameRaw=" + rawNamePlaceholder
                + ", nameResolved=" + safeDebugValue(resolvedName)
                + ", nameUnresolved=" + unresolvedName
                + ", valueRaw=" + rawValuePlaceholder
                + ", valueResolved=" + safeDebugValue(resolvedValue)
                + ", valueUnresolved=" + unresolvedValue);
    }

    private String safeDebugValue(String value) {
        return value == null ? "<null>" : value;
    }

    public void click(Player p, int slot, ClickType clickType, String title) {
        int page = Objects.requireNonNullElse(parseStateFromTitle(title), 1);
        if (slot == 0) {
            playerRanksGui.open(p);
            return;
        }
        if (slot == 8) {
            p.closeInventory();
            return;
        }
        if (isPreviousRegion(slot)) {
            open(p, Math.max(1, page - 1));
            return;
        }
        if (isNextRegion(slot)) {
            open(p, Math.min(3, page + 1));
            return;
        }

        if (!HEAD_SLOTS.contains(slot)) return;
        ItemStack clicked = p.getOpenInventory().getTopInventory().getItem(slot);
        if (clicked == null || !(clicked.getItemMeta() instanceof SkullMeta meta)) return;

        int pos = readPos(meta);
        String panel = readPanel(meta);
        if (panel == null || pos <= 0) return;

        if (clickType.isRightClick()) {
            rankService.unequipTag(p);
            p.sendMessage("§aLeaderboard tag removed.");
            return;
        }

        Map<Integer, Configs.LeaderboardPageConfig> pages = configs.gui().leaderboardsPages();
        Configs.LeaderboardPageConfig pageConfig = pages.get(page);
        if (pageConfig == null) {
            return;
        }

        String cat = panel.equals(pageConfig.left().name()) ? "category_1" : "category_2";
        String key = "tagequip:" + cat + ":" + pos;
        if (!confirms.confirm(p.getUniqueId(), key, configs.general().confirmSeconds())) {
            p.sendMessage("§eClick again to confirm equipping this tag.");
            return;
        }
        if (!rankService.equipTag(p, cat, pos, false)) {
            p.sendMessage("§cYou must unequip your current tag first or you are no longer top " + pos + ".");
            return;
        }
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
        p.sendMessage("§aLeaderboard tag equipped.");
    }


    private void applyHeadInteractionMeta(SkullMeta meta, String panelName, int pos) {
        if (meta == null) {
            return;
        }
        if (POS_KEY != null) {
            meta.getPersistentDataContainer().set(POS_KEY, PersistentDataType.INTEGER, pos);
        }
        if (PANEL_KEY != null) {
            meta.getPersistentDataContainer().set(PANEL_KEY, PersistentDataType.STRING, panelName);
        }
    }

    private int readPos(SkullMeta meta) {
        if (meta == null) {
            return 0;
        }
        Integer value = POS_KEY == null ? null : meta.getPersistentDataContainer().get(POS_KEY, PersistentDataType.INTEGER);
        if (value != null) {
            return value;
        }
        List<String> lore = meta.getLore();
        if (lore == null) {
            return 0;
        }
        String legacy = findLegacyMeta(lore, "§8pos=");
        if (legacy == null) {
            return 0;
        }
        try {
            return Integer.parseInt(legacy);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private String readPanel(SkullMeta meta) {
        if (meta == null) {
            return null;
        }
        String value = PANEL_KEY == null ? null : meta.getPersistentDataContainer().get(PANEL_KEY, PersistentDataType.STRING);
        if (value != null && !value.isBlank()) {
            return value;
        }
        List<String> lore = meta.getLore();
        if (lore == null) {
            return null;
        }
        return findLegacyMeta(lore, "§8panel=");
    }

    private String findLegacyMeta(List<String> lore, String prefix) {
        return lore.stream().filter(l -> l.startsWith(prefix)).map(l -> l.substring(prefix.length())).findFirst().orElse(null);
    }


    private ItemStack buildNavigationButton(String nexoId, int slot, Material fallback) {
        RankGuiItemFactory.NexoBuildResult result = RankGuiItemFactory.buildFromNexoId(nexoId, fallback);
        if (configs.gui().leaderboardsNavigationDebug()) {
            Bukkit.getLogger().info("[TridentRanks] Leaderboards nav button build: slot=" + slot
                    + ", requestedId=" + nexoId
                    + ", nexoResolved=" + result.nexoResolved());
            if (!result.nexoResolved()) {
                Bukkit.getLogger().warning("[TridentRanks] Leaderboards nav fallback item used for requested id: " + nexoId);
            }
        }
        return result.item();
    }

    private boolean isPreviousRegion(int slot) {
        if (slot == PREVIOUS_SLOT) {
            return true;
        }
        for (int fillerSlot : PREVIOUS_FILLER_SLOTS) {
            if (slot == fillerSlot) {
                return true;
            }
        }
        return false;
    }

    private boolean isNextRegion(int slot) {
        if (slot == NEXT_SLOT) {
            return true;
        }
        for (int fillerSlot : NEXT_FILLER_SLOTS) {
            if (slot == fillerSlot) {
                return true;
            }
        }
        return false;
    }

    private ItemStack icon(Player player, Material material, String name, String... lore) {
        return RankGuiItemFactory.icon(player, material, name, lore);
    }

    private void setLongButtonFillers(Inventory inv, ItemStack sourceButton, int[] fillerSlots) {
        if (inv == null || sourceButton == null || fillerSlots == null) {
            return;
        }
        for (int fillerSlot : fillerSlots) {
            ItemStack filler = RankGuiItemFactory.emptyButton();
            RankGuiItemFactory.applyDisplayText(sourceButton, filler, true);
            inv.setItem(fillerSlot, filler);
        }
    }

    private record TrophySlots(int top3, int top1, int top2) {
    }
}
