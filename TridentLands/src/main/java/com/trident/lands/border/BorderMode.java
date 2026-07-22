package com.trident.lands.border;

public enum BorderMode {
    PARTICLE,
    VERTICAL_WALL,
    ANIMATED_PREVIEW;

    public static BorderMode from(String value) {
        try {
            return BorderMode.valueOf(value.toUpperCase());
        } catch (Exception ignored) {
            return PARTICLE;
        }
    }
}
