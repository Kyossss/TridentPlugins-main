package me.mork.trident.ranks.gui;

import me.mork.trident.ranks.config.Configs;
import me.mork.trident.ranks.model.PlayerRankData;
import me.mork.trident.ranks.model.RankDefinition;
import me.mork.trident.ranks.service.ConfirmService;
import me.mork.trident.ranks.service.RankService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

public class PlayerRanksGui {
    private static final int[] TITLE_REGION = {45, 46, 47};
    private static final int[] LEADERBOARD_REGION = {48, 49, 50, 51, 52, 53};
    private static final int[] PROGRESS_REGION = {30, 31, 32};
    private static final int[] CURRENT_RANK_REGION = {11, 12, 13, 14, 15};
    private static final int[] CURRENT_RANK_LOGO_REGION = {21, 22, 23};
    private static final int[] CURRENT_RANK_ICON_REGION = {28, 29};
    private static final int[] NEXT_RANK_REGION = {33, 34};

    private final JavaPlugin plugin;
    private final Configs configs;
    private final RankService rankService;
    private final ConfirmService confirms;
    private final TitlesGui titlesGui;
    private final LeaderboardsGui leaderboardsGui;
    private boolean loreDebugLogged;

    public PlayerRanksGui(JavaPlugin plugin, Configs configs, RankService rankService, ConfirmService confirms, TitlesGui titlesGui, LeaderboardsGui leaderboardsGui) {
        this.plugin = plugin;
        this.configs = configs;
        this.rankService = rankService;
        this.confirms = confirms;
        this.titlesGui = titlesGui;
        this.leaderboardsGui = leaderboardsGui;
    }

    public void open(Player p) {
        Inventory inv = Bukkit.createInventory(p, 54, title());
        render(p, inv);
        p.openInventory(inv);
    }

    public void refresh(Player p) {
        if (p.getOpenInventory() == null) {
            return;
        }
        Inventory inv = p.getOpenInventory().getTopInventory();
        if (inv == null || !isTitle(p.getOpenInventory().getTitle())) {
            return;
        }
        render(p, inv);
        p.updateInventory();
    }

    private void render(Player p, Inventory inv) {
        inv.setItem(0, icon(p, Material.ARROW, "§aBack to Profile", "nexo=" + configs.gui().back()));
        inv.setItem(8, icon(p, Material.BARRIER, "§cExit", "nexo=" + configs.gui().exit()));

        RankDefinition current = rankService.displayedRank(p);
        RankDefinition next = rankService.nextRank(p);

        boolean criticalOnDecay = rankService.isCriticalOnDecay(p);
        ItemStack currentInfo = icon(
                p,
                rankService.isDecaying(p) ? Material.RED_STAINED_GLASS_PANE : Material.GREEN_STAINED_GLASS_PANE,
                "§eCurrent Rank",
                "§8nexo=" + (criticalOnDecay ? configs.gui().currentRankDecayItem() : configs.gui().currentRankSafeItem()),
                "§7Display: §f" + rankService.color(current.display()),
                criticalOnDecay ? "§cDecay critical" : "§aDecay safe"
        );
        inv.setItem(13, currentInfo);

        String rankLogo = current.nexoLogo().isBlank() ? (rankService.isDecaying(p) ? configs.gui().currentRankDanger() : configs.gui().currentRankLogo()) : current.nexoLogo();
        String rankIcon = current.nexoIcon().isBlank() ? configs.gui().currentRankIcon() : current.nexoIcon();

        inv.setItem(22, icon(p, Material.NETHER_STAR,
                "§fCurrent Rank Logo",
                "§8nexo=" + rankLogo,
                "§7" + rankService.color(current.display())));

        inv.setItem(28, icon(p, Material.NAME_TAG,
                "§fCurrent Rank Icon",
                "§8nexo=" + rankIcon,
                "§7Your active rank icon."));

        if (configs.gui().glyphEnabled()) {
            Material fallback = configs.gui().glyphFallbackMaterial();
            List<String> lore = new ArrayList<>(configs.gui().glyphLore());
            String glyphId = !current.nexoGlyph().isBlank()
                    ? current.nexoGlyph()
                    : !configs.gui().glyphNexoGlyphId().isBlank()
                    ? configs.gui().glyphNexoGlyphId()
                    : configs.gui().glyphNexoItemId();
            lore.add("§8nexo=" + glyphId);
            ItemStack glyph = icon(p, fallback, configs.gui().glyphName(), lore.toArray(String[]::new));
            for (int slot : configs.gui().glyphSlots()) {
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, glyph.clone());
                }
            }
        }

        renderActionSlot(p, inv, current, next);

        if (next == null) {
            inv.setItem(33, icon(p, Material.BEDROCK,
                    "§6MAX RANK",
                    "§8nexo=" + configs.gui().maxRankItem(),
                    "§7You are at max playtime rank."));
        } else {
            String nextVisual = !next.nexoIcon().isBlank() ? next.nexoIcon()
                    : !next.nexoLogo().isBlank() ? next.nexoLogo()
                    : configs.gui().nextRankItem();
            List<String> nextRankLore = new ArrayList<>();
            nextRankLore.add("§8nexo=" + nextVisual);
            nextRankLore.add("§7Requires: §f" + next.playtimeRequiredMinutes() + " minutes");
            if (!next.nexoLogo().isBlank()) {
                nextRankLore.add("§8logo=" + next.nexoLogo());
            }
            inv.setItem(33, icon(p, Material.SUNFLOWER,
                    "§eNext Rank: " + rankService.color(next.display()),
                    nextRankLore.toArray(String[]::new)));
        }

        ItemStack titlesMain = icon(p, Material.BOOK,
                "§bTitles",
                "§8nexo=" + configs.gui().titles(),
                "§7Open title selection");
        fillRegion(inv, TITLE_REGION, 46, titlesMain);

        ItemStack leaderboardsMain = icon(p, Material.PLAYER_HEAD,
                "§dLeaderboards",
                "§8nexo=" + configs.gui().leaderboards(),
                "§7Open leaderboards and tags");
        fillRegion(inv, LEADERBOARD_REGION, 53, leaderboardsMain);

        mirrorRegionLore(inv, 46, TITLE_REGION);
        mirrorRegionLore(inv, 53, LEADERBOARD_REGION);
        mirrorRegionLore(inv, 31, PROGRESS_REGION);
        mirrorRegionLore(inv, 13, CURRENT_RANK_REGION, false);
        mirrorRegionLore(inv, 22, CURRENT_RANK_LOGO_REGION);
        mirrorRegionLore(inv, 28, CURRENT_RANK_ICON_REGION);
        mirrorRegionLore(inv, 33, NEXT_RANK_REGION);
        debugLoreMirror(inv);
    }

    private void renderActionSlot(Player p, Inventory inv, RankDefinition current, RankDefinition next) {
        boolean canRankUp = rankService.canRankUp(p);
        boolean armed = confirms.isArmed(p.getUniqueId(), "rankup");

        if (canRankUp || !configs.gui().progressEnabled() || next == null) {
            List<String> rankupLore = new ArrayList<>(armed ? configs.gui().rankupArmedLore() : configs.gui().rankupLore());
            if (rankupLore.isEmpty()) {
                rankupLore.add(armed ? "§eClick again to confirm" : "§7Click to arm");
                rankupLore.add("§7Right-click to cancel");
            }
            String rankupSource = configs.gui().rankupItem();
            if (rankupSource.toLowerCase().startsWith("nexo:")) {
                rankupLore.add(rankupSource);
            }
            ItemStack rankupItem = icon(p,
                    parseMaterial(rankupSource, armed ? Material.ORANGE_DYE : Material.LIME_DYE),
                    armed ? "§6Rank Up (Armed)" : "§aRank Up",
                    rankupLore.toArray(String[]::new)
            );
            inv.setItem(31, rankupItem);
            return;
        }

        PlayerRankData data = rankService.data(p);
        double totalHours = data.eligiblePlaytimeSeconds / 3600.0D;
        double currentRequiredHours = current.playtimeRequiredMinutes() / 60.0D;
        double nextRequiredHours = next.playtimeRequiredMinutes() / 60.0D;
        double currentHours = Math.max(0.0D, totalHours - currentRequiredHours);
        double requiredHours = Math.max(0.00001D, nextRequiredHours - currentRequiredHours);
        double progress = Math.min(1.0D, currentHours / requiredHours);
        int segments = Math.max(1, configs.gui().progressSegments());
        int filled = (int) Math.floor(progress * segments);
        int stage = Math.max(0, Math.min(7, (int) Math.floor(progress * 7.0D)));

        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < segments; i++) {
            bar.append(i < filled ? configs.gui().progressFilledChar() : configs.gui().progressEmptyChar());
        }

        List<String> lore = new ArrayList<>(configs.gui().progressLore());
        if (lore.isEmpty()) {
            lore.add("§7Progress: §f{progress_bar}");
            lore.add("§7Hours: §f{current_hours}§7/§f{required_hours}");
        }
        lore.replaceAll(line -> line
                .replace("{progress_bar}", bar.toString())
                .replace("{current_hours}", String.format("%.2f", currentHours))
                .replace("{required_hours}", String.format("%.2f", requiredHours)));
        String progressItem = resolveProgressItem(stage);
        if (progressItem.toLowerCase().startsWith("nexo:")) {
            lore.add(progressItem);
        }

        ItemStack progressBarItem = icon(
                p,
                parseMaterial(progressItem, Material.CLOCK),
                configs.gui().progressName(),
                lore.toArray(String[]::new)
        );
        inv.setItem(31, progressBarItem);
    }


    private void mirrorRegionLore(Inventory inv, int sourceSlot, int[] targetSlots) {
        mirrorRegionLore(inv, sourceSlot, targetSlots, true);
    }

    private void mirrorRegionLore(Inventory inv, int sourceSlot, int[] targetSlots, boolean forceEmptyButtonFillers) {
        ItemStack source = inv.getItem(sourceSlot);
        if (source == null || source.getType().isAir()) {
            return;
        }
        for (int slot : targetSlots) {
            if (slot == sourceSlot || slot < 0 || slot >= inv.getSize()) {
                continue;
            }
            ItemStack target = ensureLoreTarget(inv, slot, forceEmptyButtonFillers);
            if (target == null) {
                continue;
            }
            ItemStack updatedTarget = target.clone();
            applyLoreOnly(source, updatedTarget, true);
            inv.setItem(slot, updatedTarget);
        }
    }

    private ItemStack ensureLoreTarget(Inventory inv, int slot, boolean forceEmptyButtonFillers) {
        if (forceEmptyButtonFillers) {
            return RankGuiItemFactory.emptyButton();
        }
        ItemStack existing = inv.getItem(slot);
        if (existing != null && !existing.getType().isAir()) {
            return existing;
        }
        return RankGuiItemFactory.emptyButton();
    }

    private void applyLoreOnly(ItemStack source, ItemStack target, boolean copyName) {
        RankGuiItemFactory.applyLoreOnly(source, target, copyName);
    }

    private String resolveProgressItem(int stage) {
        if (!configs.gui().progressNexoStages().isEmpty() && stage < configs.gui().progressNexoStages().size()) {
            return "nexo:" + configs.gui().progressNexoStages().get(stage);
        }
        return "nexo:" + configs.gui().progressNexoBaseId() + stage;
    }

    private Material parseMaterial(String materialOrProvider, Material fallback) {
        if (materialOrProvider == null) {
            return fallback;
        }
        Material parsed = Material.matchMaterial(materialOrProvider);
        if (parsed != null) {
            return parsed;
        }
        if (materialOrProvider.toLowerCase().startsWith("nexo:")) {
            return fallback;
        }
        return fallback;
    }

    private void fillRegion(Inventory inv, int[] slots, int mainSlot, ItemStack source) {
        for (int slot : slots) {
            if (slot < 0 || slot >= inv.getSize()) {
                continue;
            }
            if (slot == mainSlot) {
                continue;
            }
            ItemStack existing = inv.getItem(slot);
            ItemStack slotItem;
            if (existing == null || existing.getType().isAir()) {
                slotItem = RankGuiItemFactory.emptyButton();
            } else {
                slotItem = existing.clone();
            }
            RankGuiItemFactory.applyLoreOnly(source, slotItem, true);
            inv.setItem(slot, slotItem);
        }
        if (mainSlot >= 0 && mainSlot < inv.getSize()) {
            inv.setItem(mainSlot, source.clone());
        }
    }

    public boolean isTitle(String title) {
        if (title == null) {
            return false;
        }
        String stripped = title.replace('§', '&').toUpperCase();
        return stripped.contains("PLAYER RANKS") || title.equals(title());
    }

    private String title() {
        String glyph = configs.gui().playerRanksTitleGlyph();
        String text = configs.gui().playerRanksTitle();
        String glyphFmt = glyph == null ? "" : glyph.replace('&', '§');
        return glyphFmt + (text == null ? "PLAYER RANKS" : text).replace('&', '§');
    }

    public void click(Player p, int slot, ClickType clickType) {
        if (slot == 0) {
            openProfileMenu(p);
            return;
        }
        if (slot == 8) {
            p.closeInventory();
            return;
        }

        if (slot == 31) {
            if (!rankService.canRankUp(p)) {
                return;
            }
            if (clickType.isRightClick()) {
                confirms.clear(p.getUniqueId(), "rankup");
                p.sendMessage("§7Rank up confirmation cancelled.");
                refresh(p);
                return;
            }
            boolean confirmed = confirms.confirm(p.getUniqueId(), "rankup", configs.general().confirmSeconds());
            if (!confirmed) {
                p.sendMessage("§eClick again to confirm rank up.");
                refresh(p);
                return;
            }
            if (!rankService.rankUp(p)) {
                p.sendMessage("§cYou cannot rank up right now.");
                refresh(p);
                return;
            }
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            p.sendMessage("§aRanked up successfully.");
            refresh(p);
            return;
        }

        if (contains(TITLE_REGION, slot)) {
            titlesGui.open(p);
            return;
        }
        if (contains(LEADERBOARD_REGION, slot)) {
            leaderboardsGui.open(p, 1);
        }
    }


    private void openProfileMenu(Player player) {
        Plugin tridentMenu = Bukkit.getPluginManager().getPlugin("TridentMenu");
        if (tridentMenu == null || !tridentMenu.isEnabled()) {
            player.sendMessage("§cProfile menu is unavailable right now (TridentMenu missing).");
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                Method openMenu = tridentMenu.getClass().getMethod("openMenu", Player.class, String.class, String.class);
                openMenu.invoke(tridentMenu, player, "profile", null);
            } catch (ReflectiveOperationException ex) {
                player.sendMessage("§cUnable to open profile menu right now.");
                plugin.getLogger().warning("Failed to open TridentMenu profile for " + player.getName() + ": " + ex.getMessage());
            }
        });
    }

    private void debugLoreMirror(Inventory inv) {
        if (!configs.gui().playerRanksDebug() || loreDebugLogged) {
            return;
        }
        loreDebugLogged = true;
        Logger logger = plugin.getLogger();
        debugSlots(logger, inv, "titles", new int[]{45, 46, 47});
        debugSlots(logger, inv, "leaderboards", new int[]{48, 49, 50, 51, 52, 53});
        debugSlots(logger, inv, "progress", PROGRESS_REGION);
    }

    private void debugSlots(Logger logger, Inventory inv, String region, int[] slots) {
        for (int slot : slots) {
            ItemStack item = inv.getItem(slot);
            boolean hasLore = item != null && item.hasItemMeta() && item.getItemMeta().hasLore();
            int loreLength = hasLore ? item.getItemMeta().getLore().size() : 0;
            String type = item == null ? "null" : item.getType().name();
            logger.info("[RanksGUI][debug] region=" + region + " slot=" + slot + " type=" + type + " loreLines=" + loreLength);
        }
    }

    private boolean contains(int[] arr, int slot) {
        return Arrays.stream(arr).anyMatch(s -> s == slot);
    }

    private ItemStack icon(Player player, Material material, String name, String... loreLines) {
        return RankGuiItemFactory.icon(player, material, name, loreLines);
    }
}
