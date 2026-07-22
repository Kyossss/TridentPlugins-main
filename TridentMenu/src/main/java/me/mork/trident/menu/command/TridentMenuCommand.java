package me.mork.trident.menu.command;

import me.mork.trident.menu.TridentMenu;
import me.mork.trident.menu.config.MenuConfigLoader;
import me.mork.trident.menu.config.MenuDefinition;
import me.mork.trident.menu.registry.MenuRegistry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import me.mork.core.api.command.TridentCommandModule;

import java.util.List;

public final class TridentMenuCommand implements TridentCommandModule {

    private final TridentMenu plugin;

    public TridentMenuCommand(TridentMenu plugin) {
        this.plugin = plugin;
    }

    @Override
    public String name() {
        return "menu";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§cUsage: /trident menu <open|reload>");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("trident.menu.reload")) {
                sender.sendMessage("§cYou do not have permission to do this.");
                return true;
            }
            reloadMenus(sender);
            return true;
        }

        if (!args[0].equalsIgnoreCase("open")) {
            sender.sendMessage("§cUsage: /trident menu <open|reload>");
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can open menus.");
            return true;
        }

        String menuId = args.length >= 2 ? args[1] : plugin.menus().all().stream().findFirst().map(MenuDefinition::id).orElse("profile");
        String page = args.length >= 3 ? args[2] : null;
        plugin.openMenu(player, menuId, page);
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            if (sender.hasPermission("trident.menu.reload")) {
                return List.of("open", "reload");
            }
            return List.of("open");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("open")) {
            return plugin.menus().all().stream().map(MenuDefinition::id).toList();
        }
        return List.of();
    }

    @Override
    public List<String> helpLines() {
        return List.of(
                "/trident menu open [menuId] [page]",
                "/trident menu reload"
        );
    }

    @Override
    public String permission() {
        return null;
    }

    private void reloadMenus(CommandSender sender) {
        try {
            plugin.reloadConfig();

            MenuRegistry registry = plugin.menus();
            registry.clear();

            new MenuConfigLoader(plugin, registry).loadAll();

            sender.sendMessage("§aTridentMenu menus reloaded successfully.");
            plugin.getLogger().info("Menus reloaded via command.");

        } catch (Exception e) {
            sender.sendMessage("§cMenu reload failed. Check console.");
            plugin.getLogger().severe("Menu reload failed:");
            e.printStackTrace();
        }
    }

}
