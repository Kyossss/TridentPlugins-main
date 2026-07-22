package me.mork.trident.menu.action;

import org.bukkit.configuration.ConfigurationSection;

public record MenuAction(
        ActionType type,
        String plugin,
        String call,
        String command,
        String page,
        String message,
        String sound
) {

    public static MenuAction from(ConfigurationSection section) {
        // No action block → no action (valid)
        if (section == null) {
            return null;
        }

        String typeRaw = section.getString("type");
        if (typeRaw == null) {
            throw new IllegalStateException("Menu action missing 'type'");
        }

        ActionType type;
        try {
            type = ActionType.valueOf(typeRaw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "Unknown menu action type: " + typeRaw
            );
        }

        // Parse all possible fields safely
        String plugin = section.getString("plugin");
        String call = section.getString("call");
        String command = section.getString("command");
        String page = section.getString("page");
        String message = section.getString("message");
        String sound = section.getString("sound");

        return new MenuAction(
                type,
                plugin,
                call,
                command,
                page,
                message,
                sound
        );
    }
}
