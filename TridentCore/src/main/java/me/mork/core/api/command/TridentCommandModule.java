package me.mork.core.api.command;

import org.bukkit.command.CommandSender;

import java.util.List;

public interface TridentCommandModule {

    String name();

    boolean execute(CommandSender sender, String[] args);

    List<String> tabComplete(CommandSender sender, String[] args);

    default List<String> helpLines() {
        return List.of();
    }

    default String permission() {
        return null;
    }
}
