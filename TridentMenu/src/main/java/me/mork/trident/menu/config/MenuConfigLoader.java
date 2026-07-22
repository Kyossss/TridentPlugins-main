package me.mork.trident.menu.config;

import me.mork.trident.menu.registry.MenuRegistry;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class MenuConfigLoader {

    private final JavaPlugin plugin;
    private final MenuRegistry registry;

    public MenuConfigLoader(JavaPlugin plugin, MenuRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
    }

    public void loadAll() {
        File menuDir = new File(plugin.getDataFolder(), "menus");

        if (!menuDir.exists()) {
            menuDir.mkdirs();
            plugin.getLogger().warning("No menus found. Created /menus folder.");
            // ❗ DO NOT return — allow next restart / reload to load files
            return;
        }

        File[] files = menuDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null || files.length == 0) {
            plugin.getLogger().warning("No menu files found in /menus.");
            return;
        }

        for (File file : files) {
            loadFile(file);
        }
    }

    private void loadFile(File file) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);

        if (!yaml.contains("menu")) {
            throw new IllegalStateException(
                    "Menu file " + file.getName() + " missing 'menu' root"
            );
        }

        MenuDefinition menu = MenuDefinition.fromYaml(yaml);
        validateTabsReferencePages(menu, file.getName());
        registry.register(menu);

        plugin.getLogger().info("Loaded menu: " + menu.id());
    }

    /**
     * Tabs must point at keys that exist under {@code pages:}. A common mistake is trimming
     * {@code pages} while leaving {@code tabs} — then tab clicks log openPage MISSING.
     */
    private void validateTabsReferencePages(MenuDefinition menu, String fileName) {
        for (MenuTabDefinition tab : menu.tabs().values()) {
            String pageId = tab.page();
            if (pageId == null || pageId.isBlank()) {
                throw new IllegalStateException(
                        "Menu '" + menu.id() + "' in " + fileName + ": tab '" + tab.id()
                                + "' has an empty page id."
                );
            }
            if (!menu.pages().containsKey(pageId)) {
                throw new IllegalStateException(
                        "Menu '" + menu.id() + "' in " + fileName + ": tab '" + tab.id()
                                + "' references page '" + pageId + "' but that key is missing under pages:."
                                + " Defined pages: " + menu.pages().keySet()
                                + ". Add a '" + pageId + ":' block under pages: (see menus/profile.yml in the plugin JAR),"
                                + " or delete plugins/TridentMenu/menus/profile.yml and restart once to install the default."
                );
            }
        }
    }
}
