package me.mork.core.command;

import me.mork.core.api.command.TridentCommandModule;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.*;
import java.util.stream.Collectors;

public final class TridentCommandDispatcher implements CommandExecutor, TabCompleter {

    private final TridentCommandModuleRegistry registry;

    public TridentCommandDispatcher(TridentCommandModuleRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        TridentCommandModule module = getModules().get(args[0].toLowerCase(Locale.ROOT));
        if (module == null) {
            sender.sendMessage("§cUnknown module: §f" + args[0]);
            sendHelp(sender);
            return true;
        }

        if (module.permission() != null && !module.permission().isBlank() && !sender.hasPermission(module.permission())) {
            sender.sendMessage("§cYou do not have permission to use this module.");
            return true;
        }

        String[] moduleArgs = Arrays.copyOfRange(args, 1, args.length);
        return module.execute(sender, moduleArgs);
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            return getModules().values().stream()
                    .filter(module -> module.permission() == null || module.permission().isBlank() || sender.hasPermission(module.permission()))
                    .map(TridentCommandModule::name)
                    .sorted()
                    .collect(Collectors.toList());
        }

        TridentCommandModule module = getModules().get(args[0].toLowerCase(Locale.ROOT));
        if (module == null) {
            return List.of();
        }

        String[] moduleArgs = Arrays.copyOfRange(args, 1, args.length);
        return module.tabComplete(sender, moduleArgs);
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§e/trident <module> <args>");
        Map<String, TridentCommandModule> modules = getModules();
        if (modules.isEmpty()) {
            sender.sendMessage("§7No command modules are currently registered.");
            return;
        }

        sender.sendMessage("§eAvailable modules:");
        modules.values().stream()
                .filter(module -> module.permission() == null || module.permission().isBlank() || sender.hasPermission(module.permission()))
                .sorted(Comparator.comparing(TridentCommandModule::name))
                .forEach(module -> {
                    sender.sendMessage("§e- " + module.name());
                    for (String line : module.helpLines()) {
                        sender.sendMessage("§7  " + line);
                    }
                });
    }

    private Map<String, TridentCommandModule> getModules() {
        Map<String, TridentCommandModule> merged = new HashMap<>();
        if (registry != null) {
            for (TridentCommandModule module : registry.all()) {
                merged.put(module.name().toLowerCase(Locale.ROOT), module);
            }
        }

        for (RegisteredServiceProvider<TridentCommandModule> provider :
                Bukkit.getServicesManager().getRegistrations(TridentCommandModule.class)) {
            TridentCommandModule module = provider.getProvider();
            if (module != null) {
                merged.put(module.name().toLowerCase(Locale.ROOT), module);
            }
        }

        return merged;
    }
}
