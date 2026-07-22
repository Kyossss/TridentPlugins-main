package com.trident.lands.permission;

public enum PermissionNode {
    ADMIN("tridentlands.admin"),
    ADMIN_SETTINGS("tridentlands.admin.settings"),
    BYPASS("tridentlands.bypass"),
    AUTOCLAIM("tridentlands.autoclaim"),
    SETTINGS("tridentlands.settings"),
    MARKET("tridentlands.market"),
    ALLY("tridentlands.ally"),
    SNAPSHOT("tridentlands.snapshot"),
    EVENTS("tridentlands.events");

    private final String node;

    PermissionNode(String node) {
        this.node = node;
    }

    public String node() {
        return node;
    }
}
