package me.mork.trident.showcase.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.config.ShowcaseConfig;
import me.mork.trident.showcase.gui.ShowcaseMenus;
import me.mork.trident.showcase.model.CatalogItem;
import me.mork.trident.showcase.nexo.NexoUtil;
import me.mork.trident.showcase.service.ShowcaseManager;
import me.mork.trident.showcase.storage.ShowcaseStorage;
import org.bukkit.FluidCollisionMode;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class ShowcaseCommand implements CommandExecutor, TabCompleter {

    private final TridentShowcase plugin;

    public ShowcaseCommand(TridentShowcase plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        ShowcaseConfig cfg = plugin.showcaseConfig();
        if (args.length == 0) {
            sendHelp(player, label);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "add" -> {
                if (!player.hasPermission("trident.showcase.admin")) {
                    player.sendMessage(cfg.prefixed(cfg.message("no-permission")));
                    return true;
                }
                if (args.length < 3) {
                    player.sendMessage(cfg.prefixed(net.kyori.adventure.text.Component.text("Usage: /" + label + " add <name...> <nexo_id>", net.kyori.adventure.text.format.NamedTextColor.YELLOW)));
                    return true;
                }
                String nexoId = args[args.length - 1];
                String rawName = String.join(" ", Arrays.copyOfRange(args, 1, args.length - 1));
                String key = ShowcaseManager.normalizeCatalogKey(rawName);
                if (key.isBlank()) {
                    player.sendMessage(cfg.prefixed(net.kyori.adventure.text.Component.text("Invalid name.", net.kyori.adventure.text.format.NamedTextColor.RED)));
                    return true;
                }
                if (!NexoUtil.isValidId(nexoId)) {
                    player.sendMessage(cfg.prefixed(cfg.message("nexo-required")));
                    return true;
                }
                ShowcaseStorage storage = plugin.storage();
                if (storage.catalog(key) != null) {
                    player.sendMessage(cfg.prefixed(cfg.message("catalog-exists")));
                    return true;
                }
                CatalogItem item = new CatalogItem(key, rawName.replace('_', ' '), nexoId, cfg.defaultPrice(), cfg.defaultStock());
                storage.putCatalog(item);
                player.sendMessage(cfg.prefixed(net.kyori.adventure.text.Component.text("Added catalog entry '" + key + "'.", net.kyori.adventure.text.format.NamedTextColor.GREEN)));
            }
            case "create" -> {
                if (!player.hasPermission("trident.showcase.admin")) {
                    player.sendMessage(cfg.prefixed(cfg.message("no-permission")));
                    return true;
                }
                if (args.length < 2) {
                    ShowcaseMenus.openCatalogPick(player, plugin);
                    return true;
                }
                String key = ShowcaseManager.normalizeCatalogKey(args[1]);
                ShowcaseStorage storage = plugin.storage();
                if (storage.catalog(key) == null) {
                    player.sendMessage(cfg.prefixed(cfg.message("catalog-missing")));
                    return true;
                }
                Block block = player.getTargetBlockExact(cfg.blockReach(), FluidCollisionMode.NEVER);
                if (block == null || block.getType().isAir()) {
                    player.sendMessage(cfg.prefixed(cfg.message("no-block")));
                    return true;
                }
                if (plugin.manager().placeShowcase(block.getLocation(), key)) {
                    player.sendMessage(cfg.prefixed(cfg.message("placed")));
                } else {
                    player.sendMessage(cfg.prefixed(cfg.message("catalog-missing")));
                }
            }
            case "menu" -> {
                if (!player.hasPermission("trident.showcase.admin")) {
                    player.sendMessage(cfg.prefixed(cfg.message("no-permission")));
                    return true;
                }
                ShowcaseMenus.openAdminCatalog(player, plugin, 0);
            }
            case "reload" -> {
                if (!player.hasPermission("trident.showcase.admin")) {
                    player.sendMessage(cfg.prefixed(cfg.message("no-permission")));
                    return true;
                }
                plugin.reloadAll();
                player.sendMessage(cfg.prefixed(net.kyori.adventure.text.Component.text("Reloaded config and menu.yml.", net.kyori.adventure.text.format.NamedTextColor.GREEN)));
            }
            default -> sendHelp(player, label);
        }
        return true;
    }

    private void sendHelp(Player player, String label) {
        player.sendMessage(net.kyori.adventure.text.Component.text("--- TridentShowcase ---", net.kyori.adventure.text.format.NamedTextColor.GOLD));
        player.sendMessage(net.kyori.adventure.text.Component.text("/" + label + " add <name> <nexo_id>", net.kyori.adventure.text.format.NamedTextColor.GRAY));
        player.sendMessage(net.kyori.adventure.text.Component.text("/" + label + " create [name]", net.kyori.adventure.text.format.NamedTextColor.GRAY));
        player.sendMessage(net.kyori.adventure.text.Component.text("/" + label + " menu", net.kyori.adventure.text.format.NamedTextColor.GRAY));
        player.sendMessage(net.kyori.adventure.text.Component.text("/" + label + " reload", net.kyori.adventure.text.format.NamedTextColor.GRAY));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("trident.showcase.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> out = new ArrayList<>();
            String p = args[0].toLowerCase(Locale.ROOT);
            for (String s : List.of("add", "create", "menu", "reload")) {
                if (s.startsWith(p)) {
                    out.add(s);
                }
            }
            return out;
        }
        if (args.length == 2 && "create".equalsIgnoreCase(args[0])) {
            String p = args[1].toLowerCase(Locale.ROOT);
            List<String> keys = new ArrayList<>();
            for (String k : plugin.storage().catalogView().keySet()) {
                if (k.startsWith(p)) {
                    keys.add(k);
                }
            }
            return keys;
        }
        return Collections.emptyList();
    }
}
