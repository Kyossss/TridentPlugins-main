package me.mork.core.service;

import java.util.HashMap;
import java.util.Map;

public class ServiceRegistry {

    private final Map<Class<?>, Object> services = new HashMap<>();

    public <T extends TridentService> void register(Class<T> type, T service) {
        services.put(type, service);
    }

    public <T extends TridentService> T get(Class<T> type) {
        return type.cast(services.get(type));
    }

    public void unregister(Class<?> type) {
        services.remove(type);
    }

    public boolean has(Class<?> type) {
        return services.containsKey(type);
    }
}
