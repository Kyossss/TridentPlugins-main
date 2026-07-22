package me.mork.trident.ranks.config;

import me.mork.trident.ranks.model.RankDefinition;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.*;

public class Configs {
    private final JavaPlugin plugin;
    private GeneralConfig general;
    private GuiConfig gui;
    private PlaceholderConfig placeholders;
    private List<RankDefinition> mainRanks = new ArrayList<>();
    private List<RankDefinition> staffRanks = new ArrayList<>();
    private Map<String, RankStyleConfig> rankStyles = new LinkedHashMap<>();
    private Map<String, TitleConfig> titles = new LinkedHashMap<>();
    private List<LeaderboardCategory> categories = new ArrayList<>();

    public Configs(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        this.general = GeneralConfig.from(plugin.getConfig());
        this.gui = GuiConfig.from(plugin.getConfig());
        this.placeholders = PlaceholderConfig.from(plugin.getConfig());

        File ranksFile = new File(plugin.getDataFolder(), "ranks.yml");
        this.mainRanks = loadMainRanks(ranksFile);
        this.staffRanks = loadStaffRanks(ranksFile);
        this.rankStyles = loadRankStyles(ranksFile);
        this.titles = loadTitles(new File(plugin.getDataFolder(), "titles.yml"));
        this.categories = loadCategories(new File(plugin.getDataFolder(), "leaderboards.yml"));
    }

    public GeneralConfig general() { return general; }
    public GuiConfig gui() { return gui; }
    public PlaceholderConfig placeholders() { return placeholders; }
    public List<RankDefinition> mainRanks() { return mainRanks; }
    public List<RankDefinition> staffRanks() { return staffRanks; }
    public Map<String, RankStyleConfig> rankStyles() { return rankStyles; }
    public Map<String, TitleConfig> titles() { return titles; }
    public List<LeaderboardCategory> categories() { return categories; }

    public Optional<RankDefinition> findMain(String id) {
        if (id == null) return Optional.empty();
        return mainRanks.stream().filter(r -> r.id().equalsIgnoreCase(id)).findFirst();
    }

    public Optional<RankDefinition> findStaff(String id) {
        if (id == null) return Optional.empty();
        return staffRanks.stream().filter(r -> r.id().equalsIgnoreCase(id)).findFirst();
    }

    public Optional<LeaderboardCategory> findCategory(String id) {
        return categories.stream().filter(c -> c.id().equalsIgnoreCase(id)).findFirst();
    }

    private List<RankDefinition> loadMainRanks(File file) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection grouped = yml.getConfigurationSection("ranks");
        if (grouped != null) {
            return loadRanksByType(grouped, "playtime");
        }
        ConfigurationSection section = yml.getConfigurationSection("playtime_ranks");
        if (section == null) {
            section = yml.getConfigurationSection("main_ranks");
        }
        List<RankDefinition> list = new ArrayList<>();
        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(key);
                if (s == null) continue;
                list.add(new RankDefinition(
                        key,
                        "playtime",
                        c(s, "display", key),
                        c(s, "prefix", ""),
                        c(s, "color", "&f"),
                        s.getLong("playtime_required_minutes", s.getLong("playtime-minutes", 0)),
                        s.getBoolean("decay.enabled", true),
                        parseDurationSeconds(c(s, "decay.after", c(s, "decay_after", "14d"))),
                        parseDurationSeconds(c(s, "decay.step", c(s, "decay_step_time", "1d"))),
                        null,
                        c(s, "nexo.glyph", ""),
                        c(s, "nexo.icon", ""),
                        c(s, "nexo.logo", "")
                ));
            }
        }
        list.sort(Comparator.comparingLong(RankDefinition::playtimeRequiredMinutes));
        return list;
    }

    private List<RankDefinition> loadStaffRanks(File file) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection grouped = yml.getConfigurationSection("ranks");
        if (grouped != null) {
            List<RankDefinition> groupedStaff = loadRanksByType(grouped, "staff");
            groupedStaff.sort(Comparator.comparingLong(RankDefinition::playtimeRequiredMinutes).reversed());
            return groupedStaff;
        }
        ConfigurationSection section = yml.getConfigurationSection("staff_ranks");
        List<RankDefinition> list = new ArrayList<>();
        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(key);
                if (s == null) continue;
                list.add(new RankDefinition(
                        key,
                        "staff",
                        c(s, "display", key),
                        c(s, "prefix", ""),
                        c(s, "color", "&c"),
                        s.getLong("weight", 0),
                        false,
                        0,
                        0,
                        c(s, "permission", "tridentranks.staff." + key),
                        c(s, "nexo.glyph", ""),
                        c(s, "nexo.icon", ""),
                        c(s, "nexo.logo", "")
                ));
            }
        }
        list.sort(Comparator.comparingLong(RankDefinition::playtimeRequiredMinutes).reversed());
        return list;
    }

    private List<RankDefinition> loadRanksByType(ConfigurationSection grouped, String type) {
        List<RankDefinition> list = new ArrayList<>();
        for (String key : grouped.getKeys(false)) {
            ConfigurationSection s = grouped.getConfigurationSection(key);
            if (s == null || !type.equalsIgnoreCase(c(s, "type", "playtime"))) {
                continue;
            }
            boolean isStaff = "staff".equalsIgnoreCase(type);
            list.add(new RankDefinition(
                    key,
                    type,
                    c(s, "display", key),
                    c(s, "prefix", ""),
                    c(s, "color", isStaff ? "&c" : "&f"),
                    s.getLong("playtime_required_minutes", s.getLong("playtime-minutes", s.getLong("weight", 0))),
                    s.getBoolean("decay.enabled", !isStaff),
                    parseDurationSeconds(c(s, "decay.after", c(s, "decay_after", "14d"))),
                    parseDurationSeconds(c(s, "decay.step", c(s, "decay_step_time", "1d"))),
                    isStaff ? c(s, "permission", "tridentranks.staff." + key) : null,
                    c(s, "nexo.glyph", ""),
                    c(s, "nexo.icon", ""),
                    c(s, "nexo.logo", "")
            ));
        }
        list.sort(Comparator.comparingLong(RankDefinition::playtimeRequiredMinutes));
        return list;
    }

    private Map<String, RankStyleConfig> loadRankStyles(File file) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yml.getConfigurationSection("rank_display");
        Map<String, RankStyleConfig> map = new LinkedHashMap<>();
        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(key);
                if (s == null) continue;
                map.put(key.toLowerCase(Locale.ROOT), new RankStyleConfig(
                        c(s, "display_name", key),
                        c(s, "prefix_template", ""),
                        c(s, "suffix_template", ""),
                        c(s, "color", "&f"),
                        c(s, "decaying_text", "&cDECAY")
                ));
            }
        }
        return map;
    }

    private Map<String, TitleConfig> loadTitles(File file) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yml.getConfigurationSection("titles");
        Map<String, TitleConfig> map = new LinkedHashMap<>();
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(id);
                if (s == null) continue;
                map.put(id, new TitleConfig(
                        id,
                        c(s, "display", id),
                        s.getString("permission"),
                        parseMaterial(c(s, "gui_item.material", "NAME_TAG")),
                        s.getBoolean("safe_confirm", false),
                        c(s, "nexo.logo", c(s, "glyphKey", "")),
                        c(s, "nexo.icon", "")
                ));
            }
        }
        return map;
    }

    private List<LeaderboardCategory> loadCategories(File file) {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        List<LeaderboardCategory> list = new ArrayList<>();
        ConfigurationSection section = yml.getConfigurationSection("categories");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(id);
                if (s == null) continue;
                list.add(new LeaderboardCategory(
                        id,
                        c(s, "display", id),
                        c(s, "aj_key", id),
                        c(s, "tags.top1", c(s, "tags.1", "&6[#1]")),
                        c(s, "tags.top2", c(s, "tags.2", "&7[#2]")),
                        c(s, "tags.top3", c(s, "tags.3", "&c[#3]")),
                        c(s, "icon.top1", "GOLD_INGOT"),
                        c(s, "icon.top2", "IRON_INGOT"),
                        c(s, "icon.top3", "BRICK"),
                        c(s, "nexo.logo.top1", ""),
                        c(s, "nexo.logo.top2", ""),
                        c(s, "nexo.logo.top3", ""),
                        c(s, "nexo.icon.top1", c(s, "icon.top1", "")),
                        c(s, "nexo.icon.top2", c(s, "icon.top2", "")),
                        c(s, "nexo.icon.top3", c(s, "icon.top3", ""))
                ));
            }
        }
        return list;
    }

    private static String c(ConfigurationSection s, String path, String def) {
        return s.getString(path, def);
    }

    private static Material parseMaterial(String id) {
        Material material = Material.matchMaterial(id);
        return material == null ? Material.STONE : material;
    }

    public static long parseDurationSeconds(String in) {
        if (in == null || in.isBlank()) return 0;
        try {
            if (in.endsWith("d")) return Long.parseLong(in.substring(0, in.length() - 1)) * 86400L;
            if (in.endsWith("h")) return Long.parseLong(in.substring(0, in.length() - 1)) * 3600L;
            if (in.endsWith("m")) return Long.parseLong(in.substring(0, in.length() - 1)) * 60L;
            if (in.endsWith("s")) return Long.parseLong(in.substring(0, in.length() - 1));
            return Long.parseLong(in);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    public record GeneralConfig(boolean afkEnabled,
                                int afkTimeoutSeconds,
                                float minMoveDelta,
                                float minRotationDelta,
                                int confirmSeconds,
                                boolean decayEnabled,
                                int decayProtectionMinutes,
                                int decayCheckIntervalSeconds,
                                boolean hooksUsePlaceholderApi,
                                boolean hooksUseAjLeaderboards,
                                boolean autoSwapTag,
                                int leaderboardRefreshSeconds,
                                boolean debug) {
        public static GeneralConfig from(FileConfiguration c) {
            return new GeneralConfig(
                    c.getBoolean("afk.enabled", true),
                    c.getInt("afk.timeout_seconds", 10),
                    (float) c.getDouble("afk.min_move_delta", 0.01),
                    (float) c.getDouble("afk.min_rotation_delta", 2.0),
                    c.getInt("confirm.click_again_window_seconds", 4),
                    c.getBoolean("decay.enabled", true),
                    c.getInt("decay.reset_required_active_minutes", 30),
                    c.getInt("decay.check_interval_seconds", 60),
                    c.getBoolean("hooks.use_placeholderapi", true),
                    c.getBoolean("hooks.use_ajleaderboards", true),
                    c.getBoolean("tags.auto_swap", true),
                    c.getInt("leaderboards.refresh_interval_seconds", 60),
                    c.getBoolean("debug", false)
            );
        }
    }

    public record GuiConfig(String currentRankLogo,
                            String currentRankIcon,
                            String currentRankDanger,
                            String currentRankSafeItem,
                            String currentRankDecayItem,
                            String nextRankItem,
                            String maxRankItem,
                            String rankUp,
                            String rankUpConfirm,
                            String titles,
                            String leaderboards,
                            String back,
                            String exit,
                            String categorySelector,
                            String pagePrevious,
                            String pageNext,
                            boolean glyphEnabled,
                            List<Integer> glyphSlots,
                            String glyphNexoGlyphId,
                            String glyphNexoItemId,
                            Material glyphFallbackMaterial,
                            String glyphName,
                            List<String> glyphLore,
                            boolean progressEnabled,
                            String progressItem,
                            String progressFilledChar,
                            String progressEmptyChar,
                            int progressSegments,
                            String progressName,
                            List<String> progressLore,
                            String rankupItem,
                            List<String> rankupLore,
                            List<String> rankupArmedLore,
                            String progressNexoBaseId,
                            List<String> progressNexoStages,
                            String playerRanksTitle,
                            String playerRanksTitleGlyph,
                            boolean playerRanksDebug,
                            String leaderboardsTitle,
                            boolean leaderboardsDebug,
                            boolean leaderboardsNavigationDebug,
                            String leaderboardsTitleDefaultGlyph,
                            String leaderboardsTitlePage1Glyph,
                            String leaderboardsTitlePage2Glyph,
                            String leaderboardsTitlePage3Glyph,
                            String leaderboardsHeadsProvider,
                            String leaderboardsHeadsNexoModel,
                            String leaderboardsHeadsGuiAvatarsRank1Model,
                            String leaderboardsHeadsGuiAvatarsOtherModel,
                            Map<Integer, LeaderboardPageConfig> leaderboardsPages,
                            List<String> leaderboardsPanelLoreTop1,
                            List<String> leaderboardsPanelLoreTop2,
                            List<String> leaderboardsPanelLoreTop3) {

        public String leaderboardsTitleGlyphForPage(int page) {
            if (page <= 1) {
                return nonBlankOrDefault(leaderboardsTitlePage1Glyph, leaderboardsTitleDefaultGlyph);
            }
            if (page == 2) {
                return nonBlankOrDefault(leaderboardsTitlePage2Glyph, leaderboardsTitleDefaultGlyph);
            }
            if (page == 3) {
                return nonBlankOrDefault(leaderboardsTitlePage3Glyph, leaderboardsTitleDefaultGlyph);
            }
            return nonBlankOrDefault(leaderboardsTitleDefaultGlyph, leaderboardsTitlePage1Glyph);
        }

        private static String nonBlankOrDefault(String value, String fallback) {
            if (value != null && !value.isBlank()) {
                return value;
            }
            return fallback == null ? "" : fallback;
        }

        public static GuiConfig from(FileConfiguration c) {
            return new GuiConfig(
                    c.getString("gui.nexo.current_rank_logo", "rank_logo_default"),
                    c.getString("gui.nexo.current_rank_icon", "rank_icon_default"),
                    c.getString("gui.nexo.current_rank_danger_logo", "rank_logo_danger"),
                    c.getString("gui.nexo.current_rank_safe", "current_rank_safe"),
                    c.getString("gui.nexo.current_rank_decay", "current_rank_decay"),
                    c.getString("gui.nexo.next_rank", "rank_next_icon"),
                    c.getString("gui.nexo.max_rank", "rank_max"),
                    c.getString("gui.nexo.rank_up", "rank_up"),
                    c.getString("gui.nexo.rank_up_confirm", "rank_up_confirm"),
                    c.getString("gui.nexo.titles", "titles"),
                    c.getString("gui.nexo.leaderboards", "leaderboards"),
                    c.getString("gui.nexo.back", "back"),
                    c.getString("gui.nexo.exit", "exit"),
                    c.getString("gui.nexo.category", "category"),
                    c.getString("gui.nexo.previous_page", "previous"),
                    c.getString("gui.nexo.next_page", "next"),
                    c.getBoolean("gui.player_ranks.glyph.enabled", false),
                    c.getIntegerList("gui.player_ranks.glyph.slots").isEmpty()
                            ? List.of(c.getInt("gui.player_ranks.glyph.slot", 30))
                            : c.getIntegerList("gui.player_ranks.glyph.slots"),
                    c.getString("gui.player_ranks.glyph.nexo_glyph_id", ""),
                    c.getString("gui.player_ranks.glyph.nexo_item_id", ""),
                    parseMaterial(c.getString("gui.player_ranks.glyph.fallback_material", "GRAY_STAINED_GLASS_PANE")),
                    c.getString("gui.player_ranks.glyph.display_name", "§8"),
                    c.getStringList("gui.player_ranks.glyph.lore"),
                    c.getBoolean("gui.player_ranks.progress.enabled", true),
                    c.getString("gui.player_ranks.progress.item", "LIME_STAINED_GLASS_PANE"),
                    c.getString("gui.player_ranks.progress.filled_char", "█"),
                    c.getString("gui.player_ranks.progress.empty_char", "░"),
                    c.getInt("gui.player_ranks.progress.segments", 7),
                    c.getString("gui.player_ranks.progress.display_name", "§aProgress"),
                    c.getStringList("gui.player_ranks.progress.lore"),
                    c.getString("gui.player_ranks.rankup.item", "nexo:rank_up"),
                    c.getStringList("gui.player_ranks.rankup.lore"),
                    c.getStringList("gui.player_ranks.rankup.armed_lore"),
                    c.getString("gui.player_ranks.progress.nexo_base_id", "rank_progress_"),
                    c.getStringList("gui.player_ranks.progress.nexo_stages"),
                    c.getString("gui.player_ranks.title.text", "PLAYER RANKS"),
                    c.getString("gui.player_ranks.title.glyph", ""),
                    c.getBoolean("gui.player_ranks.debug", false),
                    c.getString("gui.leaderboards.title.text", "LEADERBOARDS"),
                    c.getBoolean("gui.leaderboards.debug", false),
                    c.getBoolean("gui.leaderboards.navigation_debug", false),
                    c.getString("gui.leaderboards.title.default", "<shift:-52><glyph:main_leaderboards1_menu_gui>"),
                    c.getString("gui.leaderboards.title.glyphs.page1", "<shift:-52><glyph:main_leaderboards1_menu_gui>"),
                    c.getString("gui.leaderboards.title.glyphs.page2", "<shift:-52><glyph:main_leaderboards2_menu_gui>"),
                    c.getString("gui.leaderboards.title.glyphs.page3", "<shift:-52><glyph:main_leaderboards3_menu_gui>"),
                    c.getString("gui.leaderboards.heads.provider", "gui_avatars"),
                    c.getString("gui.leaderboards.heads.nexo_model", "minecraft:player_head"),
                    c.getString("gui.leaderboards.heads.gui_avatars.rank1_model", "minecraft:avatar"),
                    c.getString("gui.leaderboards.heads.gui_avatars.other_model", "minecraft:avatar_mirrored"),
                    loadLeaderboardPages(c),
                    c.getStringList("gui.leaderboards.panel.lore.top1").isEmpty()
                            ? List.of("§7Player: §f{name}", "§7Value: §f{value}")
                            : c.getStringList("gui.leaderboards.panel.lore.top1"),
                    c.getStringList("gui.leaderboards.panel.lore.top2").isEmpty()
                            ? List.of("§7Player: §f{name}", "§7Value: §f{value}")
                            : c.getStringList("gui.leaderboards.panel.lore.top2"),
                    c.getStringList("gui.leaderboards.panel.lore.top3").isEmpty()
                            ? List.of("§7Player: §f{name}", "§7Value: §f{value}")
                            : c.getStringList("gui.leaderboards.panel.lore.top3")
            );
        }

        private static Map<Integer, LeaderboardPageConfig> loadLeaderboardPages(FileConfiguration c) {
            Map<Integer, LeaderboardPageConfig> pages = new LinkedHashMap<>();
            pages.put(1, new LeaderboardPageConfig(
                    loadPanel(c, 1, "left", "Top Spender", "%buycraftAPI_top_donor_global_name_{n}%", "%buycraftAPI_top_donor_global_amount_{n}%", 3),
                    loadPanel(c, 1, "right", "Most Playtime", "%ajlb_lb_statistic_time_played_{n}_alltime_name%", "%ajlb_lb_statistic_time_played_{n}_alltime_value%", 3)
            ));
            pages.put(2, new LeaderboardPageConfig(
                    loadPanel(c, 2, "left", "Most Deaths", "%ajlb_lb_statistic_deaths_{n}_alltime_name%", "%ajlb_lb_statistic_deaths_{n}_alltime_value_formatted%", 3),
                    loadPanel(c, 2, "right", "Most Kills", "%ajlb_lb_statistic_player_kills_{n}_alltime_name%", "%ajlb_lb_statistic_player_kills_{n}_alltime_value_formatted%", 3)
            ));
            pages.put(3, new LeaderboardPageConfig(
                    loadPanel(c, 3, "left", "Richest Pearls", "%ajlb_lb_coinsengine_balance_raw_pearls_{n}_alltime_name%", "%ajlb_lb_coinsengine_balance_raw_pearls_{n}_alltime_value_formatted%", 1),
                    loadPanel(c, 3, "right", "Richest Shells", "%ajlb_lb_coinsengine_balance_raw_shells_{n}_alltime_name%", "%ajlb_lb_coinsengine_balance_raw_shells_{n}_alltime_value_formatted%", 1)
            ));
            return pages;
        }

        private static LeaderboardPanelConfig loadPanel(FileConfiguration c,
                                                        int page,
                                                        String side,
                                                        String defName,
                                                        String defTopName,
                                                        String defTopValue,
                                                        int defLimit) {
            String base = "gui.leaderboards.pages." + page + "." + side;
            return new LeaderboardPanelConfig(
                    c.getString(base + ".name", defName),
                    c.getString(base + ".top_name_placeholder", defTopName),
                    c.getString(base + ".top_value_placeholder", defTopValue),
                    c.getInt(base + ".limit", defLimit)
            );
        }
    }

    public record LeaderboardPageConfig(LeaderboardPanelConfig left, LeaderboardPanelConfig right) {
    }

    public record LeaderboardPanelConfig(String name, String topNamePlaceholder, String topValuePlaceholder, int limit) {
    }

    public record PlaceholderConfig(String rankId,
                                    String rankName,
                                    String staffRankId,
                                    String staffRankName,
                                    String title,
                                    String tag,
                                    String prefix,
                                    String suffix,
                                    String combined,
                                    String decaying) {
        public static PlaceholderConfig from(FileConfiguration c) {
            return new PlaceholderConfig(
                    c.getString("placeholder_keys.rank_id", "rank_id"),
                    c.getString("placeholder_keys.rank_name", "rank_name"),
                    c.getString("placeholder_keys.staff_rank_id", "staff_rank_id"),
                    c.getString("placeholder_keys.staff_rank_name", "staff_rank_name"),
                    c.getString("placeholder_keys.title", "title"),
                    c.getString("placeholder_keys.tag", "tag"),
                    c.getString("placeholder_keys.prefix", "prefix"),
                    c.getString("placeholder_keys.suffix", "suffix"),
                    c.getString("placeholder_keys.combined", "combined"),
                    c.getString("placeholder_keys.decaying", "decaying")
            );
        }
    }

    public record RankStyleConfig(String displayName,
                                  String prefixTemplate,
                                  String suffixTemplate,
                                  String color,
                                  String decayingText) {
    }

    public record TitleConfig(String id,
                              String display,
                              String permission,
                              Material material,
                              boolean safeConfirm,
                              String nexoLogo,
                              String nexoIcon) {
    }

    public record LeaderboardCategory(String id,
                                      String display,
                                      String ajKey,
                                      String tag1,
                                      String tag2,
                                      String tag3,
                                      String iconTop1,
                                      String iconTop2,
                                      String iconTop3,
                                      String nexoLogoTop1,
                                      String nexoLogoTop2,
                                      String nexoLogoTop3,
                                      String nexoIconTop1,
                                      String nexoIconTop2,
                                      String nexoIconTop3) {
    }
}
