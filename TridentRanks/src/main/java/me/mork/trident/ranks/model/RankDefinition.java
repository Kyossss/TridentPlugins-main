package me.mork.trident.ranks.model;

public record RankDefinition(
        String id,
        String type,
        String display,
        String prefix,
        String color,
        long playtimeRequiredMinutes,
        boolean decayEnabled,
        long decayAfterSeconds,
        long decayStepSeconds,
        String staffPermission,
        String nexoGlyph,
        String nexoIcon,
        String nexoLogo
) {
    public boolean isStaff() {
        return staffPermission != null && !staffPermission.isBlank();
    }

    public boolean isPlaytime() {
        return "playtime".equalsIgnoreCase(type);
    }
}
