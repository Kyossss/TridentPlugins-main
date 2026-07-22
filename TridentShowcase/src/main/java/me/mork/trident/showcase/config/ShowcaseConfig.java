package me.mork.trident.showcase.config;

import java.util.Objects;
import me.mork.trident.showcase.TridentShowcase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.configuration.file.FileConfiguration;

public final class ShowcaseConfig {

    private final TridentShowcase plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    private String economyCurrency = "coins";
    private double rotationPerTick = 1.5;
    private double displayYOffset = 1.15;
    private int blockReach = 6;
    private long defaultPrice = 100;
    private int defaultStock = -1;
    private int maxPurchaseQuantity = 64;

    public ShowcaseConfig(TridentShowcase plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public void reload() {
        plugin.reloadConfig();
        FileConfiguration c = plugin.getConfig();
        economyCurrency = c.getString("economy-currency", "coins");
        rotationPerTick = c.getDouble("rotation-degrees-per-tick", 1.5);
        displayYOffset = c.getDouble("display-y-offset", 1.15);
        blockReach = Math.max(1, c.getInt("block-reach", 6));
        defaultPrice = Math.max(0L, c.getLong("defaults.price", 100));
        defaultStock = c.getInt("defaults.stock", -1);
        maxPurchaseQuantity = c.getInt("max-purchase-quantity", 64);
        if (maxPurchaseQuantity < 1 && maxPurchaseQuantity != -1) {
            maxPurchaseQuantity = 64;
        }
    }

    public Component message(String path) {
        String raw = plugin.getConfig().getString("messages." + path, path);
        return miniMessage.deserialize(raw);
    }

    public Component message(String path, String token, String value) {
        String raw = plugin.getConfig().getString("messages." + path, path);
        raw = raw.replace(token, value);
        return miniMessage.deserialize(raw);
    }

    public Component message(String path, String... replacements) {
        String raw = plugin.getConfig().getString("messages." + path, path);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            raw = raw.replace(replacements[i], replacements[i + 1]);
        }
        return miniMessage.deserialize(raw);
    }

    public Component guiTitle(String path) {
        String raw = plugin.getConfig().getString("gui-titles." + path, path);
        return miniMessage.deserialize(raw);
    }

    public String economyCurrency() {
        return economyCurrency;
    }

    public double rotationPerTick() {
        return rotationPerTick;
    }

    public double displayYOffset() {
        return displayYOffset;
    }

    public int blockReach() {
        return blockReach;
    }

    public long defaultPrice() {
        return defaultPrice;
    }

    public int defaultStock() {
        return defaultStock;
    }

    public int maxPurchaseQuantity() {
        return maxPurchaseQuantity;
    }

    public Component prefixed(Component line) {
        Component prefix = message("prefix");
        return prefix.append(line);
    }
}
