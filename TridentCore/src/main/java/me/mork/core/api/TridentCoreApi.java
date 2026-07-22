package me.mork.core.api;

import me.mork.core.lifecycle.ProfileLookup;
import me.mork.core.api.economy.EconomyService;
import me.mork.core.service.ServiceRegistry;

public interface TridentCoreApi {
    ProfileLookup getProfileLookup();
    EconomyService economy();
    ServiceRegistry services();
    DatabaseProvider databaseProvider();
}
