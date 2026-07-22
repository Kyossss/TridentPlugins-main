package com.trident.lands.api;

import com.trident.lands.config.LandsConfig;

public interface ConfigService {

    LandsConfig current();

    void reload();

    void save();
}
