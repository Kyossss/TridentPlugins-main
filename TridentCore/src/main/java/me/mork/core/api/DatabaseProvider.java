package me.mork.core.api;

import java.sql.Connection;

public interface DatabaseProvider {
    Connection getConnection();
}
