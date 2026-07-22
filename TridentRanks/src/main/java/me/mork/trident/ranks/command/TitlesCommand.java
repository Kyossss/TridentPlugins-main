package me.mork.trident.ranks.command;

import me.mork.trident.ranks.gui.TitlesGui;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TitlesCommand implements CommandExecutor {
    private final TitlesGui gui;

    public TitlesCommand(TitlesGui gui) {
        this.gui = gui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player p) gui.open(p);
        return true;
    }
}
