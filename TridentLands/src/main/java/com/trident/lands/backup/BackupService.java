package com.trident.lands.backup;

import com.trident.lands.config.LandsConfig;
import com.trident.lands.storage.Database;
import com.trident.lands.storage.DatabaseType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class BackupService {

    private final JavaPlugin plugin;
    private final Database database;
    private volatile LandsConfig config;

    public BackupService(JavaPlugin plugin, Database database, LandsConfig config) {
        this.plugin = plugin;
        this.database = database;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public String createBackup() throws IOException {
        File folder = new File(plugin.getDataFolder(), config.backup().folder());
        if (!folder.exists()) {
            folder.mkdirs();
        }
        String id = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        File backup = new File(folder, id + (database.type() == DatabaseType.SQLITE ? ".db.bak" : ".meta.bak"));
        if (database.type() == DatabaseType.SQLITE) {
            File dbFile = new File(plugin.getDataFolder(), plugin.getConfig().getString("database.sqlite-file", "lands.db"));
            Files.copy(dbFile.toPath(), backup.toPath());
        } else {
            Files.writeString(backup.toPath(), "MySQL backup marker created at " + id + System.lineSeparator());
        }
        enforceRetention(folder);
        return id;
    }

    public List<String> listBackups() {
        File folder = new File(plugin.getDataFolder(), config.backup().folder());
        if (!folder.exists()) {
            return List.of();
        }
        File[] files = folder.listFiles();
        if (files == null) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (File file : files) {
            names.add(file.getName());
        }
        names.sort(Comparator.reverseOrder());
        return names;
    }

    public boolean restoreBackup(String id) throws IOException {
        File folder = new File(plugin.getDataFolder(), config.backup().folder());
        File[] matches = folder.listFiles((dir, name) -> name.startsWith(id));
        if (matches == null || matches.length == 0) {
            return false;
        }
        File file = matches[0];
        if (database.type() != DatabaseType.SQLITE || !file.getName().endsWith(".db.bak")) {
            return false;
        }
        File dbFile = new File(plugin.getDataFolder(), plugin.getConfig().getString("database.sqlite-file", "lands.db"));
        Files.copy(file.toPath(), dbFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    private void enforceRetention(File folder) throws IOException {
        File[] files = folder.listFiles();
        if (files == null || files.length <= config.backup().retention()) {
            return;
        }
        List<File> sorted = new ArrayList<>(List.of(files));
        sorted.sort(Comparator.comparingLong(File::lastModified).reversed());
        for (int i = config.backup().retention(); i < sorted.size(); i++) {
            Files.deleteIfExists(sorted.get(i).toPath());
        }
    }
}
