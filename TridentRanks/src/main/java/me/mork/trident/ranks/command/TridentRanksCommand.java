package me.mork.trident.ranks.command;

import me.mork.trident.ranks.TridentRanks;
import me.mork.trident.ranks.model.PlayerRankData;
import me.mork.trident.ranks.service.RankService;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class TridentRanksCommand implements CommandExecutor, TabCompleter {
    private final TridentRanks plugin;
    private final RankService rankService;

    public TridentRanksCommand(TridentRanks plugin, RankService rankService) {
        this.plugin = plugin;
        this.rankService = rankService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "set" -> {
                if (!hasPermission(sender, "trident.ranks.set")) return true;
                if (args.length != 3) {
                    sender.sendMessage("§cUsage: /trident ranks set <player> <rank>");
                    return true;
                }
                OfflinePlayer target = resolvePlayer(args[1]);
                if (target == null) {
                    sender.sendMessage("§cPlayer not found.");
                    return true;
                }
                String rankId = args[2];
                if (!rankService.rankExists(rankId)) {
                    sender.sendMessage("§cRank '" + rankId + "' does not exist.");
                    return true;
                }
                if (!rankService.setRank(target, rankId)) {
                    sender.sendMessage("§cFailed to set rank.");
                    return true;
                }
                rankService.save(target.getUniqueId());
                sender.sendMessage("§aSet §f" + target.getName() + " §ato rank §f" + rankId);
                return true;
            }
            case "remove" -> {
                if (!hasPermission(sender, "trident.ranks.remove")) return true;
                if (args.length != 3) {
                    sender.sendMessage("§cUsage: /trident ranks remove <player> <rank>");
                    return true;
                }
                OfflinePlayer target = resolvePlayer(args[1]);
                if (target == null) {
                    sender.sendMessage("§cPlayer not found.");
                    return true;
                }
                String rankId = args[2];
                if (!rankService.rankExists(rankId)) {
                    sender.sendMessage("§cRank '" + rankId + "' does not exist.");
                    return true;
                }
                if (!rankService.removeRank(target, rankId)) {
                    sender.sendMessage("§cThat player does not have rank '" + rankId + "'.");
                    return true;
                }
                sender.sendMessage("§aRemoved rank §f" + rankId + " §afrom §f" + target.getName());
                return true;
            }
            case "addplaytime" -> {
                if (!hasPermission(sender, "trident.ranks.addplaytime")) return true;
                if (args.length != 3) {
                    sender.sendMessage("§cUsage: /trident ranks addplaytime <player> <minutes>");
                    return true;
                }
                OfflinePlayer target = resolvePlayer(args[1]);
                if (target == null) {
                    sender.sendMessage("§cPlayer not found.");
                    return true;
                }
                int minutes;
                try {
                    minutes = Integer.parseInt(args[2]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage("§cMinutes must be a positive integer.");
                    return true;
                }
                if (minutes <= 0) {
                    sender.sendMessage("§cMinutes must be a positive integer.");
                    return true;
                }
                rankService.addPlaytimeMinutes(target, minutes);
                rankService.save(target.getUniqueId());
                sender.sendMessage("§aAdded §f" + minutes + " §aminutes of playtime to §f" + target.getName());
                return true;
            }
            case "resetdecay" -> {
                if (!hasPermission(sender, "trident.ranks.resetdecay")) return true;
                if (args.length != 2) {
                    sender.sendMessage("§cUsage: /trident ranks resetdecay <player>");
                    return true;
                }
                OfflinePlayer target = resolvePlayer(args[1]);
                if (target == null) {
                    sender.sendMessage("§cPlayer not found.");
                    return true;
                }
                rankService.resetDecay(target);
                sender.sendMessage("§aReset decay for §f" + target.getName());
                return true;
            }
            case "reload" -> {
                if (!hasPermission(sender, "trident.ranks.reload")) return true;
                plugin.reloadAll();
                sender.sendMessage("§aTridentRanks configuration reloaded.");
                return true;
            }
            case "info" -> {
                if (!hasPermission(sender, "trident.ranks.info")) return true;
                if (args.length != 2) {
                    sender.sendMessage("§cUsage: /trident ranks info <player>");
                    return true;
                }
                OfflinePlayer target = resolvePlayer(args[1]);
                if (target == null) {
                    sender.sendMessage("§cPlayer not found.");
                    return true;
                }
                PlayerRankData data = rankService.data(target);
                String currentRank = data.rankId == null ? "none" : data.rankId;
                String decayStatus = data.decayStartMillis > 0 ? "active" : "inactive";
                sender.sendMessage("§6Player: §f" + target.getName());
                sender.sendMessage("§6Current Rank: §f" + currentRank);
                sender.sendMessage("§6Playtime: §f" + formatPlaytime(data.eligiblePlaytimeSeconds));
                sender.sendMessage("§6Decay: §f" + decayStatus);
                return true;
            }
            default -> {
                sendUsage(sender);
                return true;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("set", "remove", "addplaytime", "resetdecay", "reload", "info");
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("set") || sub.equals("remove") || sub.equals("addplaytime") || sub.equals("resetdecay") || sub.equals("info")) {
                return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
            }
            return Collections.emptyList();
        }

        if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("set")) {
                return rankService.allMainRankIds();
            }
            return Collections.emptyList();
        }

        return Collections.emptyList();
    }

    private boolean hasPermission(CommandSender sender, String node) {
        if (sender.hasPermission("trident.ranks.admin") || sender.hasPermission(node)) {
            return true;
        }
        sender.sendMessage("§cYou do not have permission.");
        return false;
    }

    private OfflinePlayer resolvePlayer(String input) {
        Player online = Bukkit.getPlayerExact(input);
        if (online != null) {
            return online;
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(input);
        if (offline.hasPlayedBefore() || offline.isOnline()) {
            return offline;
        }
        return null;
    }

    private String formatPlaytime(long totalSeconds) {
        long totalMinutes = totalSeconds / 60L;
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        return hours + "h " + minutes + "m";
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage("§e/trident ranks set <player> <rank>");
        sender.sendMessage("§e/trident ranks remove <player> <rank>");
        sender.sendMessage("§e/trident ranks addplaytime <player> <minutes>");
        sender.sendMessage("§e/trident ranks resetdecay <player>");
        sender.sendMessage("§e/trident ranks reload");
        sender.sendMessage("§e/trident ranks info <player>");
    }
}
