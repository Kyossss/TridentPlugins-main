package me.mork.trident.menu.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

public record MenuIcon(
        String nexoId,
        Material material,
        Integer customModelData
) {

    public static MenuIcon nexo(String nexoId) {
        return new MenuIcon(nexoId, null, null);
    }

    public static MenuIcon vanilla(Material material, Integer cmd) {
        return new MenuIcon(null, material, cmd);
    }

    public static MenuIcon empty() {
        return new MenuIcon(null, Material.BARRIER, null);
    }

    public static MenuIcon from(ConfigurationSection section) {
        if (section == null) {
            return empty();
        }

        String nexo = section.getString("nexo");
        if (nexo != null) {
            return nexo(nexo);
        }

        Material material = Material.matchMaterial(
                section.getString("material", "BARRIER")
        );

        Integer cmd = section.contains("custom_model_data")
                ? section.getInt("custom_model_data")
                : null;

        return vanilla(material, cmd);
    }
}

