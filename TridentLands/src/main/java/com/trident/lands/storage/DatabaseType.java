package com.trident.lands.storage;

public enum DatabaseType {
    SQLITE,
    MYSQL;

    public static DatabaseType from(String value) {
        try {
            return DatabaseType.valueOf(value.toUpperCase());
        } catch (Exception ignored) {
            return SQLITE;
        }
    }
}
