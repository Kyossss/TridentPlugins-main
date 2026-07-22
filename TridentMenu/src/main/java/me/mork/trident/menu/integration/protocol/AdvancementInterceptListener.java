package me.mork.trident.menu.integration.protocol;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import me.mork.trident.menu.TridentMenu;
import me.mork.trident.menu.gui.MenuHolder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class AdvancementInterceptListener {

    private final TridentMenu tridentMenu;

    public AdvancementInterceptListener(TridentMenu tridentMenu) {
        this.tridentMenu = tridentMenu;
    }

    public void register() {
        ProtocolLibrary.getProtocolManager().addPacketListener(
                new PacketAdapter(
                        tridentMenu,
                        ListenerPriority.HIGHEST,
                        PacketType.Play.Client.ADVANCEMENTS
                ) {
                    @Override
                    public void onPacketReceiving(PacketEvent event) {
                        Player player = event.getPlayer();
                        if (player == null || !player.isOnline()) return;

                        // Client sends ADVANCEMENTS packets during normal sync — not only when opening
                        // the advancement screen. If we close/reopen profile here while the player is
                        // already in the Trident menu (e.g. after switching tabs), they get stuck on
                        // profile_main and tab clicks appear to do nothing.
                        Bukkit.getScheduler().runTask(tridentMenu, () -> {
                            if (!player.isOnline()) {
                                return;
                            }
                            if (player.getOpenInventory().getTopInventory().getHolder()
                                    instanceof MenuHolder) {
                                tridentMenu.menuDebug(player, "ADV packet: skip (MenuHolder open)");
                                return;
                            }
                            // Between close and reopen during tab switch there is often no MenuHolder
                            // for a tick; still suppress so we do not force profile_main.
                            if (tridentMenu.hadTridentMenuActivityRecently(player, 600L)) {
                                tridentMenu.menuDebug(player, "ADV packet: skip (recent menu activity)");
                                return;
                            }

                            tridentMenu.menuDebug(player, "ADV packet: close + open profile_main");
                            player.closeInventory();

                            Bukkit.getScheduler().runTaskLater(tridentMenu, () -> {
                                if (!player.isOnline()) {
                                    return;
                                }
                                if (player.getOpenInventory().getTopInventory().getHolder()
                                        instanceof MenuHolder) {
                                    tridentMenu.menuDebug(player, "ADV delayed: skip (MenuHolder)");
                                    return;
                                }
                                if (tridentMenu.hadTridentMenuActivityRecently(player, 600L)) {
                                    tridentMenu.menuDebug(player, "ADV delayed: skip (recent activity)");
                                    return;
                                }
                                tridentMenu.menuDebug(player, "ADV delayed: openMenu profile_main");
                                tridentMenu.openMenu(player, "profile", "profile_main");
                            }, 1L);
                        });
                    }
                }
        );
    }
}
