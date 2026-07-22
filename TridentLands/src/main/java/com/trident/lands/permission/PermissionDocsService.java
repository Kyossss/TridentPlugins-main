package com.trident.lands.permission;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class PermissionDocsService {

    private final JavaPlugin plugin;

    public PermissionDocsService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void generate() {
        try {
            File file = new File(plugin.getDataFolder(), "permissions.txt");
            List<String> lines = new ArrayList<>();
            lines.add("TridentLands Permission Nodes");
            lines.add("=============================");
            for (PermissionNode node : PermissionNode.values()) {
                lines.add(node.node());
            }
            Files.write(file.toPath(), lines);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to generate permissions.txt: " + e.getMessage());
        }
    }
}
