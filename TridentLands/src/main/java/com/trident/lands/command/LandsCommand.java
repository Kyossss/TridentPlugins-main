package com.trident.lands.command;

import com.trident.lands.alliance.ClaimAllianceInvite;
import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimStatus;
import com.trident.lands.claim.ClaimType;
import com.trident.lands.claim.ExpandDirection;
import com.trident.lands.claim.TrustRole;
import com.trident.lands.claim.event.ClaimExpandEvent;
import com.trident.lands.config.ConfigManager;
import com.trident.lands.backup.BackupService;
import com.trident.lands.gui.AdminGuiService;
import com.trident.lands.gui.AchievementGuiService;
import com.trident.lands.gui.ClaimMapGuiService;
import com.trident.lands.gui.ClaimSettingsGuiService;
import com.trident.lands.gui.ClaimUpgradeGuiService;
import com.trident.lands.service.LandAllianceService;
import com.trident.lands.service.LandEventService;
import com.trident.lands.service.BorderVisualizationService;
import com.trident.lands.service.ClaimLogService;
import com.trident.lands.service.ClaimManager;
import com.trident.lands.service.MarketplaceService;
import com.trident.lands.service.ProtectionService;
import com.trident.lands.service.TeleportService;
import com.trident.lands.service.AchievementService;
import com.trident.lands.lang.LangService;
import com.trident.lands.metrics.DiagnosticsService;
import com.trident.lands.storage.snapshot.ClaimSnapshotService;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntSupplier;

public final class LandsCommand implements CommandExecutor, TabCompleter {

    private final ClaimManager claimManager;
    private final BorderVisualizationService borderService;
    private final TeleportService teleportService;
    private final ProtectionService protectionService;
    private final AdminGuiService adminGuiService;
    private final ClaimSettingsGuiService settingsGui;
    private final ClaimUpgradeGuiService upgradeGui;
    private final ClaimMapGuiService mapGui;
    private final MarketplaceService marketplaceService;
    private final ClaimLogService logService;
    private final LandAllianceService allianceService;
    private final ClaimSnapshotService snapshotService;
    private final AchievementGuiService achievementGuiService;
    private final AchievementService achievementService;
    private final LandEventService eventService;
    private final ConfigManager configManager;
    private final BackupService backupService;
    private final DiagnosticsService diagnosticsService;
    private final LangService langService;
    private final IntSupplier mapSizeSupplier;
    private final Runnable reloadAction;
    private final JavaPlugin plugin;

    public LandsCommand(
            ClaimManager claimManager,
            BorderVisualizationService borderService,
            TeleportService teleportService,
            ProtectionService protectionService,
            AdminGuiService adminGuiService,
            ClaimSettingsGuiService settingsGui,
            ClaimUpgradeGuiService upgradeGui,
            ClaimMapGuiService mapGui,
            MarketplaceService marketplaceService,
            ClaimLogService logService,
            LandAllianceService allianceService,
            ClaimSnapshotService snapshotService,
            AchievementGuiService achievementGuiService,
            AchievementService achievementService,
            LandEventService eventService,
            ConfigManager configManager,
            BackupService backupService,
            DiagnosticsService diagnosticsService,
            LangService langService,
            IntSupplier mapSizeSupplier,
            Runnable reloadAction,
            JavaPlugin plugin
    ) {
        this.claimManager = claimManager;
        this.borderService = borderService;
        this.teleportService = teleportService;
        this.protectionService = protectionService;
        this.adminGuiService = adminGuiService;
        this.settingsGui = settingsGui;
        this.upgradeGui = upgradeGui;
        this.mapGui = mapGui;
        this.marketplaceService = marketplaceService;
        this.logService = logService;
        this.allianceService = allianceService;
        this.snapshotService = snapshotService;
        this.achievementGuiService = achievementGuiService;
        this.achievementService = achievementService;
        this.eventService = eventService;
        this.configManager = configManager;
        this.backupService = backupService;
        this.diagnosticsService = diagnosticsService;
        this.langService = langService;
        this.mapSizeSupplier = mapSizeSupplier;
        this.reloadAction = reloadAction;
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("tridentlands.admin")) {
                sender.sendMessage("No permission.");
                return true;
            }
            reloadAction.run();
            sender.sendMessage("TridentLands configuration reloaded.");
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command (except reload).");
            return true;
        }

        if (args.length == 0) {
            player.sendRichMessage("<yellow>/lands claim|unclaim|show|home|sethome|trust|untrust|admin|reload");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "claim" -> handleClaim(player, args);
            case "unclaim" -> claimManager.removeClaim(player, player.getChunk())
                    .thenAccept(removed -> player.sendRichMessage(removed ? "<green>Chunk unclaimed." : "<red>No claim here."));
            case "show" -> claimManager.getClaimAt(player.getLocation()).ifPresentOrElse(
                    claim -> borderService.showBorder(player, claim),
                    () -> player.sendRichMessage("<red>You are not inside a claim.")
            );
            case "home" -> teleportService.teleportHome(player);
            case "sethome" -> {
                teleportService.setHome(player);
                player.sendRichMessage("<green>Claim home set.");
            }
            case "expand" -> handleExpand(player, args);
            case "trust" -> handleTrust(player, args);
            case "untrust" -> handleUntrust(player, args);
            case "adminclaim" -> claimManager.createClaim(player, player.getChunk(), ClaimType.ADMIN)
                    .thenAccept(claim -> player.sendRichMessage("<green>Admin claim created."))
                    .exceptionally(ex -> {
                        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                        player.sendRichMessage("<red>" + cause.getMessage());
                        return null;
                    });
            case "inspect" -> {
                boolean enabled = protectionService.toggleInspector(player);
                player.sendRichMessage(enabled ? "<green>Inspector enabled." : "<yellow>Inspector disabled.");
            }
            case "bypass" -> {
                boolean enabled = protectionService.toggleBypass(player);
                player.sendRichMessage(enabled ? "<green>Bypass enabled." : "<yellow>Bypass disabled.");
            }
            case "settings" -> settingsGui.open(player);
            case "upgrades" -> upgradeGui.open(player);
            case "sell" -> handleSell(player, args);
            case "buy" -> handleBuy(player);
            case "cancel" -> handleCancel(player);
            case "logs" -> handleLogs(player);
            case "map" -> mapGui.open(player, mapSizeSupplier.getAsInt());
            case "rename" -> handleRename(player, args);
            case "icon" -> handleIcon(player, args);
            case "ally" -> handleAlly(player, args);
            case "snapshot" -> handleSnapshot(player, args);
            case "achievements" -> achievementGuiService.open(player);
            case "event" -> handleEvent(player, args);
            case "backup" -> handleBackup(player, args);
            case "debug", "stats", "profile" -> handleDiagnostics(player, sub);
            case "admin" -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("settings")) {
                    adminGuiService.openAdminSettingsMenu(player);
                } else {
                    adminGuiService.openAdminMenu(player);
                }
            }
            case "reload" -> player.sendRichMessage("<green>Use from console or with admin permission.");
            default -> player.sendRichMessage("<red>Unknown sub-command.");
        }
        return true;
    }

    private void handleClaim(Player player, String[] args) {
        if (args.length == 1) {
            claimManager.createClaim(player, player.getChunk())
                    .thenAccept(claim -> {
                        achievementService.increment(player.getUniqueId(), "builder_i", 1);
                        player.sendRichMessage("<green>Chunk claimed.");
                    })
                    .exceptionally(ex -> {
                        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                        player.sendRichMessage("<red>" + cause.getMessage());
                        return null;
                    });
            return;
        }
        if (args.length >= 3 && args[1].equalsIgnoreCase("radius")) {
            int radius;
            try {
                radius = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                player.sendRichMessage("<red>Radius must be a number.");
                return;
            }
            List<Chunk> chunks = new ArrayList<>();
            Chunk center = player.getChunk();
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    chunks.add(center.getWorld().getChunkAt(center.getX() + x, center.getZ() + z));
                }
            }
            if (chunks.isEmpty()) {
                player.sendRichMessage("<red>No chunks to claim.");
                return;
            }
            CompletableFuture<Claim> chain = claimManager.createClaim(player, chunks.get(0));
            for (int i = 1; i < chunks.size(); i++) {
                Chunk chunk = chunks.get(i);
                chain = chain.thenCompose(ignored -> claimManager.createClaim(player, chunk));
            }
            chain.thenAccept(last -> player.sendRichMessage(
                    "<green>Radius claim finished: <yellow>" + chunks.size() + "</yellow> chunks."
            )).exceptionally(ex -> {
                Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                player.sendRichMessage("<red>" + cause.getMessage());
                return null;
            });
            return;
        }
        player.sendRichMessage("<red>Usage: /lands claim or /lands claim radius <size>");
    }

    private void handleExpand(Player player, String[] args) {
        if (args.length < 3) {
            player.sendRichMessage("<red>Usage: /lands expand <direction> <amount>");
            return;
        }
        ExpandDirection direction;
        try {
            direction = ExpandDirection.from(args[1]);
        } catch (IllegalArgumentException ex) {
            player.sendRichMessage("<red>Direction must be north/south/east/west.");
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            player.sendRichMessage("<red>Amount must be a number.");
            return;
        }
        if (amount < 1) {
            player.sendRichMessage("<red>Amount must be at least 1.");
            return;
        }
        Chunk center = player.getChunk();
        Claim source = claimManager.getClaimAt(player.getLocation()).orElse(null);
        Chunk first = direction.offset(center, 1);
        CompletableFuture<Claim> chain = claimManager.createClaim(player, first).thenApply(claim -> {
            if (source != null) {
                Bukkit.getScheduler().runTask(plugin,
                        () -> Bukkit.getPluginManager().callEvent(new ClaimExpandEvent(player, source, first)));
            }
            return claim;
        });
        for (int i = 2; i <= amount; i++) {
            final Chunk expandChunk = direction.offset(center, i);
            chain = chain.thenCompose(ignored -> claimManager.createClaim(player, expandChunk).thenApply(claim -> {
                if (source != null) {
                    Bukkit.getScheduler().runTask(plugin,
                            () -> Bukkit.getPluginManager().callEvent(new ClaimExpandEvent(player, source, expandChunk)));
                }
                return claim;
            }));
        }
        chain.thenAccept(last -> player.sendRichMessage("<green>Expansion completed."))
                .exceptionally(ex -> {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    player.sendRichMessage("<red>" + cause.getMessage());
                    return null;
                });
    }

    private void handleTrust(Player player, String[] args) {
        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /lands trust [builder|admin|visitor] <player>");
            return;
        }
        final TrustRole role;
        String targetName = args[1];
        if (args.length >= 3) {
            role = TrustRole.valueOf(args[1].toUpperCase(Locale.ROOT));
            targetName = args[2];
        } else {
            role = TrustRole.VISITOR;
        }

        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            player.sendRichMessage("<red>Target not online.");
            return;
        }
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null || !claim.ownerUUID().equals(player.getUniqueId())) {
            player.sendRichMessage("<red>You must stand in your own claim.");
            return;
        }
        claimManager.trust(claim, target.getUniqueId(), role).thenRun(() ->
                player.sendRichMessage("<green>Trusted <yellow>" + target.getName() + "</yellow> as <yellow>" + role + "</yellow>.")
        ).exceptionally(ex -> {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            player.sendRichMessage("<red>Could not save trust: " + cause.getMessage());
            return null;
        });
    }

    private void handleUntrust(Player player, String[] args) {
        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /lands untrust <player>");
            return;
        }
        UUID target = Bukkit.getOfflinePlayer(args[1]).getUniqueId();
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null || !(claim.ownerUUID().equals(player.getUniqueId()) || claim.status() == ClaimStatus.ABANDONED)) {
            player.sendRichMessage("<red>You must stand in your own claim.");
            return;
        }
        claimManager.untrust(claim, target).thenRun(() ->
                player.sendRichMessage("<green>Player untrusted.")
        ).exceptionally(ex -> {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            player.sendRichMessage("<red>Could not update trust: " + cause.getMessage());
            return null;
        });
    }

    private void handleSell(Player player, String[] args) {
        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /lands sell <price>");
            return;
        }
        double price;
        try {
            price = Double.parseDouble(args[1]);
        } catch (NumberFormatException ex) {
            player.sendRichMessage("<red>Price must be a number.");
            return;
        }
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null || !claim.ownerUUID().equals(player.getUniqueId())) {
            player.sendRichMessage("<red>You must stand in your own claim.");
            return;
        }
        marketplaceService.list(claim, price).thenRun(() ->
                player.sendRichMessage("<green>Claim listed for <gold>" + price + "</gold>."));
    }

    private void handleBuy(Player player) {
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null) {
            player.sendRichMessage("<red>No claim here.");
            return;
        }
        marketplaceService.buy(claim, player.getUniqueId()).thenAccept(success -> {
            if (!success) {
                player.sendRichMessage("<red>Claim is not listed or you cannot afford it.");
                return;
            }
            claimManager.transferOwnership(claim, player.getUniqueId());
            player.sendRichMessage("<green>You bought this claim.");
        });
    }

    private void handleCancel(Player player) {
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null || !claim.ownerUUID().equals(player.getUniqueId())) {
            player.sendRichMessage("<red>You must stand in your own claim.");
            return;
        }
        marketplaceService.cancel(claim).thenRun(() -> player.sendRichMessage("<yellow>Claim listing cancelled."));
    }

    private void handleLogs(Player player) {
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null) {
            player.sendRichMessage("<red>No claim here.");
            return;
        }
        logService.latest(claim, 10).thenAccept(logs -> {
            if (logs.isEmpty()) {
                player.sendRichMessage("<gray>No logs found.");
                return;
            }
            player.sendRichMessage("<yellow>Recent claim logs:");
            logs.forEach(log -> player.sendRichMessage("<gray>" + log.timestamp() + " <white>" + log.action() + " <gray>by <white>" + Bukkit.getOfflinePlayer(log.actorUuid()).getName()));
        });
    }

    private void handleRename(Player player, String[] args) {
        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /lands rename <name>");
            return;
        }
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null || !claim.ownerUUID().equals(player.getUniqueId())) {
            player.sendRichMessage("<red>You must stand in your own claim.");
            return;
        }
        String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        int maxLen = configManager.current().names().maxLength();
        if (name.length() > maxLen) {
            player.sendRichMessage("<red>Name is too long. Max length: " + maxLen);
            return;
        }
        claim.setName(name);
        claimManager.updateMeta(claim);
        player.sendRichMessage("<green>Claim renamed to <yellow>" + name + "</yellow>.");
    }

    private void handleIcon(Player player, String[] args) {
        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /lands icon <id>");
            return;
        }
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null || !claim.ownerUUID().equals(player.getUniqueId())) {
            player.sendRichMessage("<red>You must stand in your own claim.");
            return;
        }
        String icon = args[1].toLowerCase(Locale.ROOT);
        if (!configManager.current().icons().available().contains(icon)) {
            player.sendRichMessage("<red>Icon not allowed. Available: " + String.join(", ", configManager.current().icons().available()));
            return;
        }
        claim.setIcon(icon);
        claimManager.updateMeta(claim);
        player.sendRichMessage("<green>Claim icon set to <yellow>" + icon + "</yellow>.");
    }

    private void handleAlly(Player player, String[] args) {
        if (!player.hasPermission("tridentlands.ally")) {
            player.sendRichMessage("<red>No permission.");
            return;
        }
        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /lands ally invite <player> | accept | remove <player>");
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "invite" -> {
                if (args.length < 3) {
                    player.sendRichMessage("<red>Usage: /lands ally invite <player>");
                    return;
                }
                Player target = Bukkit.getPlayerExact(args[2]);
                if (target == null) {
                    player.sendRichMessage("<red>Player not online.");
                    return;
                }
                Claim from = claimManager.getClaimAt(player.getLocation()).orElse(null);
                Claim to = claimManager.getClaimAt(target.getLocation()).orElse(null);
                if (from == null || to == null || !from.ownerUUID().equals(player.getUniqueId()) || !to.ownerUUID().equals(target.getUniqueId())) {
                    player.sendRichMessage("<red>Both players must stand in their own claims.");
                    return;
                }
                allianceService.invite(from, to, player.getUniqueId(), target.getUniqueId());
                player.sendRichMessage("<green>Alliance invite sent.");
                target.sendRichMessage("<yellow>You received an alliance invite. Use /lands ally accept");
            }
            case "accept" -> {
                ClaimAllianceInvite invite = allianceService.pendingInvite(player.getUniqueId()).orElse(null);
                if (invite == null) {
                    player.sendRichMessage("<red>No pending alliance invite.");
                    return;
                }
                Claim first = claimManager.getClaimById(invite.fromClaimId());
                Claim second = claimManager.getClaimById(invite.toClaimId());
                if (first == null || second == null) {
                    player.sendRichMessage("<red>Invite is no longer valid.");
                    allianceService.clearInvite(player.getUniqueId());
                    return;
                }
                allianceService.createAlliance(first, second).thenRun(() -> {
                    allianceService.clearInvite(player.getUniqueId());
                    player.sendRichMessage("<green>Alliance accepted.");
                    Player inviter = Bukkit.getPlayer(invite.inviter());
                    if (inviter != null) {
                        inviter.sendRichMessage("<green>Your alliance invite was accepted.");
                    }
                });
            }
            case "remove" -> {
                if (args.length < 3) {
                    player.sendRichMessage("<red>Usage: /lands ally remove <player>");
                    return;
                }
                Player target = Bukkit.getPlayerExact(args[2]);
                if (target == null) {
                    player.sendRichMessage("<red>Player not online.");
                    return;
                }
                Claim first = claimManager.getClaimAt(player.getLocation()).orElse(null);
                Claim second = claimManager.getClaimAt(target.getLocation()).orElse(null);
                if (first == null || second == null || !first.ownerUUID().equals(player.getUniqueId())) {
                    player.sendRichMessage("<red>You must stand in your own claim.");
                    return;
                }
                allianceService.removeAlliance(first, second).thenRun(() ->
                        player.sendRichMessage("<yellow>Alliance removed."));
            }
            default -> player.sendRichMessage("<red>Usage: /lands ally invite <player> | accept | remove <player>");
        }
    }

    private void handleSnapshot(Player player, String[] args) {
        if (!player.hasPermission("tridentlands.snapshot")) {
            player.sendRichMessage("<red>No permission.");
            return;
        }
        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /lands snapshot create|restore");
            return;
        }
        Claim claim = claimManager.getClaimAt(player.getLocation()).orElse(null);
        if (claim == null) {
            player.sendRichMessage("<red>No claim here.");
            return;
        }
        if (args[1].equalsIgnoreCase("create")) {
            snapshotService.createSnapshot(claim).thenAccept(file ->
                    player.sendRichMessage("<green>Snapshot created: " + file.getName()));
            return;
        }
        if (args[1].equalsIgnoreCase("restore")) {
            snapshotService.restoreSnapshot(claim).thenAccept(success ->
                    player.sendRichMessage(success ? "<green>Snapshot restore started." : "<red>No snapshot found."));
            return;
        }
        player.sendRichMessage("<red>Usage: /lands snapshot create|restore");
    }

    private void handleEvent(Player player, String[] args) {
        if (!player.hasPermission("tridentlands.events")) {
            player.sendRichMessage("<red>No permission.");
            return;
        }
        if (args.length < 3) {
            player.sendRichMessage("<red>Usage: /lands event <name> <on|off>");
            return;
        }
        String eventName = args[1].toLowerCase(Locale.ROOT);
        boolean enabled = args[2].equalsIgnoreCase("on");
        eventService.setEnabled(eventName, enabled);
        player.sendRichMessage("<green>Event <yellow>" + eventName + "</yellow> set to <yellow>" + enabled + "</yellow>.");
    }

    private void handleBackup(Player player, String[] args) {
        if (!player.hasPermission("tridentlands.admin")) {
            player.sendRichMessage(langService.message("messages.no-permission"));
            return;
        }
        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /lands backup create|restore <id>|list");
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "create" -> {
                try {
                    String id = backupService.createBackup();
                    player.sendRichMessage("<green>Backup created: <yellow>" + id + "</yellow>");
                } catch (Exception e) {
                    player.sendRichMessage("<red>Backup failed: " + e.getMessage());
                }
            }
            case "list" -> {
                List<String> backups = backupService.listBackups();
                if (backups.isEmpty()) {
                    player.sendRichMessage("<gray>No backups found.");
                    return;
                }
                player.sendRichMessage("<yellow>Backups:");
                backups.forEach(name -> player.sendRichMessage("<gray>- " + name));
            }
            case "restore" -> {
                if (args.length < 3) {
                    player.sendRichMessage("<red>Usage: /lands backup restore <id>");
                    return;
                }
                try {
                    boolean ok = backupService.restoreBackup(args[2]);
                    player.sendRichMessage(ok
                            ? "<green>Backup restored. Restart server to fully apply."
                            : "<red>Backup not found or unsupported for this database.");
                } catch (Exception e) {
                    player.sendRichMessage("<red>Restore failed: " + e.getMessage());
                }
            }
            default -> player.sendRichMessage("<red>Usage: /lands backup create|restore <id>|list");
        }
    }

    private void handleDiagnostics(Player player, String sub) {
        if (!player.hasPermission("tridentlands.admin")) {
            player.sendRichMessage(langService.message("messages.no-permission"));
            return;
        }
        diagnosticsService.debugReport().thenAccept(report ->
                player.sendRichMessage("<yellow>[" + sub.toUpperCase(Locale.ROOT) + "]</yellow> <gray>" + report));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("claim", "unclaim", "expand", "show", "home", "sethome", "trust", "untrust", "settings", "upgrades", "sell", "buy", "cancel", "logs", "map", "rename", "icon", "ally", "snapshot", "backup", "achievements", "event", "debug", "stats", "profile", "adminclaim", "inspect", "bypass", "admin", "reload");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("expand")) {
            return List.of("north", "south", "east", "west");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("trust")) {
            return List.of("builder", "admin", "visitor");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("admin")) {
            return List.of("settings");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("ally")) {
            return List.of("invite", "accept", "remove");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("snapshot")) {
            return List.of("create", "restore");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("event")) {
            return List.copyOf(configManager.current().events().multipliers().keySet());
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("event")) {
            return List.of("on", "off");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("backup")) {
            return List.of("create", "list", "restore");
        }
        return List.of();
    }
}
