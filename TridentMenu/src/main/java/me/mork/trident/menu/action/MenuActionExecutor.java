package me.mork.trident.menu.action;

import me.mork.trident.menu.TridentMenu;
import me.mork.trident.menu.gui.MenuSession;
import me.mork.trident.menu.registry.ActionRegistry;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

public final class MenuActionExecutor {

    private final ActionRegistry registry;

    public MenuActionExecutor(ActionRegistry registry) {
        this.registry = registry;
    }

    public void execute(MenuSession session, MenuAction action) {
        if (action == null) return;

        Player player = session.player();

        switch (action.type()) {

            case PLUGIN -> {
                if (action.plugin() == null || action.call() == null) {
                    TridentMenu.get().getLogger().warning("[TridentMenu] PLUGIN action missing plugin/call values.");
                    return;
                }

                // Compatibility fallback for plugins without callable API methods.
                // Allows legacy plugin-action configs to trigger menu-opening commands.
                String mappedCommand = mapPluginActionToCommand(action.plugin(), action.call());
                if (mappedCommand != null) {
                    player.performCommand(mappedCommand);
                    return;
                }

                Plugin targetPlugin = Bukkit.getPluginManager().getPlugin(action.plugin());
                if (targetPlugin == null) {
                    player.sendMessage("§cThat feature is currently unavailable.");
                    TridentMenu.get().getLogger().warning(
                            "[TridentMenu] Plugin action failed: plugin not found: " + action.plugin()
                    );
                    return;
                }

                if (!targetPlugin.isEnabled()) {
                    player.sendMessage("§cThat feature is currently unavailable.");
                    TridentMenu.get().getLogger().warning(
                            "[TridentMenu] Plugin action failed: plugin disabled: " + action.plugin()
                    );
                    return;
                }

                Method method = resolvePluginMethod(targetPlugin, action.call());
                if (method == null) {
                    player.sendMessage("§cThat feature is currently unavailable.");
                    TridentMenu.get().getLogger().warning(
                            "[TridentMenu] Plugin action failed: method not found: "
                                    + action.plugin() + "." + action.call()
                                    + "(Player) or (Player, MenuSession)"
                    );
                    return;
                }

                try {
                    if (method.getParameterCount() == 1) {
                        method.invoke(targetPlugin, player);
                    } else {
                        method.invoke(targetPlugin, player, session);
                    }
                } catch (Throwable t) {
                    player.sendMessage("§cThat feature is currently unavailable.");
                    TridentMenu.get().getLogger().warning(
                            "[TridentMenu] Plugin action failed invoking "
                                    + action.plugin() + "." + action.call() + ": "
                                    + t.getClass().getSimpleName() + " - " + t.getMessage()
                    );
                }
            }

            case COMMAND -> {
                if (action.command() == null || action.command().isBlank()) {
                    TridentMenu.get().getLogger().warning("[TridentMenu] COMMAND action missing 'command' value.");
                    return;
                }

                String command = action.command().startsWith("/")
                        ? action.command().substring(1)
                        : action.command();
                player.performCommand(command);
            }

            case PAGE -> {
                if (action.page() == null) {
                    TridentMenu.get().getLogger().warning(
                            "PAGE action missing 'page' value"
                    );
                    return;
                }

                if (session.isOnPage(action.page())) return;

                session.openPage(action.page());

                player.playSound(
                        player.getLocation(),
                        Sound.UI_BUTTON_CLICK,
                        0.8f,
                        1.2f
                );
            }

            case MESSAGE -> {
                if (action.message() != null) {
                    player.sendMessage(color(action.message()));
                }
            }

            case SOUND -> {
                if (action.sound() == null) return;

                try {
                    player.playSound(
                            player.getLocation(),
                            Sound.valueOf(action.sound().toUpperCase()),
                            1f,
                            1f
                    );
                } catch (IllegalArgumentException ex) {
                    TridentMenu.get().getLogger().warning(
                            "Invalid sound: " + action.sound()
                    );
                }
            }

            case CLOSE -> {
                player.closeInventory();
            }
        }
    }

    private String color(String input) {
        return input == null ? "" : input.replace("&", "§");
    }

    private Method resolvePluginMethod(Plugin plugin, String methodName) {
        try {
            return plugin.getClass().getMethod(methodName, Player.class);
        } catch (NoSuchMethodException ignored) {
            // Try overload with MenuSession as the second parameter.
        }

        try {
            return plugin.getClass().getMethod(methodName, Player.class, MenuSession.class);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private String mapPluginActionToCommand(String plugin, String call) {
        if (plugin == null || call == null) return null;

        String pluginId = plugin.trim().toLowerCase();
        String method = call.trim().toLowerCase();

        if ("stonkz".equals(pluginId) && "openmarket".equals(method)) {
            return "market";
        }

        if (("axauction".equals(pluginId) || "axauctions".equals(pluginId))
                && "openauction".equals(method)) {
            return "ah";
        }

        return null;
    }
}
