package me.mork.backpack.listener;

import me.mork.backpack.api.BackpackService;
import me.mork.backpack.gui.BackpackGuiHolder;
import me.mork.backpack.ui.BackpackContext;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

public class RankChangeListener implements Listener {

    private static final String RANK_CHANGE_EVENT_CLASS =
            "me.mork.trident.ranks.event.TridentRankChangeEvent";

    private final BackpackService backpackService;
    private Plugin plugin;

    public RankChangeListener(BackpackService backpackService) {
        this.backpackService = backpackService;
    }

    public void register(Plugin plugin) {
        this.plugin = plugin;
        Class<? extends Event> eventClass = resolveEventClass();
        if (eventClass == null) {
            return;
        }

        Bukkit.getPluginManager().registerEvent(
                eventClass,
                this,
                EventPriority.MONITOR,
                (listener, event) -> handleEvent(event),
                plugin
        );
    }

    @SuppressWarnings("unchecked")
    private Class<? extends Event> resolveEventClass() {
        try {
            Class<?> clazz = Class.forName(RANK_CHANGE_EVENT_CLASS);
            if (!Event.class.isAssignableFrom(clazz)) {
                return null;
            }
            return (Class<? extends Event>) clazz;
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private void handleEvent(Event event) {
        Player player = extractPlayer(event);
        if (player == null || !player.isOnline()) {
            return;
        }

        if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof BackpackGuiHolder holder)) {
            return;
        }

        BackpackContext context = holder.getContext();
        if (context == null) {
            return;
        }

        if (plugin == null) {
            context.refresh(player);
            return;
        }

        Bukkit.getScheduler().runTaskLater(
                plugin,
                () -> context.refresh(player),
                2L
        );
    }

    private Player extractPlayer(Event event) {
        try {
            Method method = event.getClass().getMethod("getPlayer");
            Object value = method.invoke(event);
            if (value instanceof Player player) {
                return player;
            }
        } catch (ReflectiveOperationException ignored) {
            // ignore
        }
        return null;
    }
}
