package me.mork.backpack.command;

import me.mork.backpack.TridentBackpack;
import me.mork.backpack.profile.BackpackProfileKeys;
import me.mork.backpack.profile.ProfileDataAccess;
import me.mork.backpack.state.BackpackPageState;
import me.mork.backpack.state.BackpackTierState;
import me.mork.backpack.state.BackpackStorageState;
import me.mork.backpack.config.BackpackConfig;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.api.command.TridentCommandModule;
import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public class TridentBackpackCommand implements TridentCommandModule {

    private final TridentBackpack plugin;
    private final TridentCoreApi core;
    private final BackpackConfig config;

    public TridentBackpackCommand(
            TridentBackpack plugin,
            TridentCoreApi core,
            BackpackConfig config
    ) {
        this.plugin = plugin;
        this.core = core;
        this.config = config;
    }

    @Override
    public String name() {
        return "backpack";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("trident.backpack.admin")) {
            sender.sendMessage("§cNo permission.");
            return true;
        }

        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        /* =========================
           RELOAD
           ========================= */
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadBackpack();
            sender.sendMessage("§aBackpack configuration reloaded.");
            return true;
        }

        if (args[0].equalsIgnoreCase("open")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("§cOnly players can open backpack.");
                return true;
            }
            if (plugin.backpackService() != null) {
                plugin.backpackService().openBackpack(player);
            }
            return true;
        }

        if (args.length < 2) {
            sendUsage(sender);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cPlayer not found.");
            return true;
        }

        TridentProfile profile =
                core.getProfileLookup()
                        .getProfile(target.getUniqueId());

        if (profile == null) {
            sender.sendMessage("§cProfile not loaded.");
            return true;
        }

        BackpackPageState pages =
                ProfileDataAccess.getOrCreate(
                        profile,
                        BackpackProfileKeys.PAGE_STATE,
                        BackpackPageState.class,
                        BackpackPageState::new
                );

        BackpackTierState tiers =
                ProfileDataAccess.getOrCreate(
                        profile,
                        BackpackProfileKeys.TIER_STATE,
                        BackpackTierState.class,
                        BackpackTierState::new
                );

        BackpackStorageState storage =
                ProfileDataAccess.getOrCreate(
                        profile,
                        BackpackProfileKeys.STORAGE_STATE,
                        BackpackStorageState.class,
                        BackpackStorageState::new
                );

        switch (args[0].toLowerCase()) {

            /* =========================
               CLEAR EVERYTHING
               ========================= */
            case "clear" -> {
                pages.clear();
                tiers.clear();
                storage.clearAll();

                pages.unlock(1); // always keep page 1

                sender.sendMessage("§aCleared backpack for §f" + target.getName());
            }

            /* =========================
               SET
               ========================= */
            case "set" -> {
                if (args.length < 3) {
                    sendUsage(sender);
                    return true;
                }

                int page = Integer.parseInt(args[2]);

                pages.unlock(page);

                if (args.length == 4) {
                    int tier = Integer.parseInt(args[3]);
                    tiers.setUnlockedTier(page, tier);
                } else {
                    tiers.setUnlockedTier(page, 1);
                }

                sender.sendMessage("§aSet backpack §f" + target.getName()
                        + " §ato page §e" + page);
            }

            /* =========================
               REMOVE
               ========================= */
            case "remove" -> {
                if (args.length < 3) {
                    sendUsage(sender);
                    return true;
                }

                int page = Integer.parseInt(args[2]);

                if (args.length == 4) {
                    int tier = Integer.parseInt(args[3]);
                    tiers.setUnlockedTier(page, Math.max(1, tier - 1));
                } else {
                    pages.remove(page);
                    tiers.clearPage(page);
                    storage.clearPage(page);
                }

                sender.sendMessage("§eModified backpack for §f" + target.getName());
            }

            default -> sendUsage(sender);
        }

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("trident.backpack.admin")) {
            return List.of();
        }

        if (args.length == 1) {
            return List.of("open", "reload", "set", "remove", "clear");
        }

        if (args[0].equalsIgnoreCase("reload")) {
            return List.of();
        }

        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .toList();
        }

        if (args.length == 3
                && (args[0].equalsIgnoreCase("set")
                || args[0].equalsIgnoreCase("remove"))) {
            return config.getPages().keySet().stream()
                    .map(String::valueOf)
                    .toList();
        }

        if (args.length == 4
                && (args[0].equalsIgnoreCase("set")
                || args[0].equalsIgnoreCase("remove"))) {
            return List.of("1", "2", "3", "4", "5");
        }

        return List.of();
    }

    @Override
    public List<String> helpLines() {
        return List.of(
                "/trident backpack open",
                "/trident backpack reload",
                "/trident backpack set <player> <page>",
                "/trident backpack set <player> <page> <tier>",
                "/trident backpack remove <player> <page>",
                "/trident backpack remove <player> <page> <tier>",
                "/trident backpack clear <player>"
        );
    }

    @Override
    public String permission() {
        return "trident.backpack.admin";
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage("§e/trident backpack open");
        sender.sendMessage("§e/trident backpack reload");
        sender.sendMessage("§e/trident backpack set <player> <page>");
        sender.sendMessage("§e/trident backpack set <player> <page> <tier>");
        sender.sendMessage("§e/trident backpack remove <player> <page>");
        sender.sendMessage("§e/trident backpack remove <player> <page> <tier>");
        sender.sendMessage("§e/trident backpack clear <player>");
    }
}
