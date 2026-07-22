package me.mork.trident.menu.action;

import org.bukkit.entity.Player;

@FunctionalInterface
public interface MenuActionHandler {
    void execute(Player player);
}
