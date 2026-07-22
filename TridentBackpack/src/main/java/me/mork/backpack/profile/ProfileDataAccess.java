package me.mork.backpack.profile;

import me.mork.core.lifecycle.TridentProfile;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public final class ProfileDataAccess {

    private static final Method GET_TYPED = findMethod(
            TridentProfile.class,
            "getPluginData",
            String.class,
            Class.class
    );
    private static final Method GET = findMethod(
            TridentProfile.class,
            "getPluginData",
            String.class
    );
    private static final Method GET_OR_CREATE = findMethod(
            TridentProfile.class,
            "getOrCreatePluginData",
            String.class,
            Supplier.class
    );
    private static final Method SET = findMethod(
            TridentProfile.class,
            "setPluginData",
            String.class,
            Object.class
    );
    private static final Method PUT = findMethod(
            TridentProfile.class,
            "putPluginData",
            String.class,
            Object.class
    );
    private static final Method PLUGIN_DATA = findMethod(
            TridentProfile.class,
            "pluginData"
    );

    private ProfileDataAccess() {}

    public static <T> T get(
            TridentProfile profile,
            String key,
            Class<T> type
    ) {
        if (profile == null || key == null || type == null) {
            return null;
        }

        if (GET_TYPED != null) {
            Object value = invoke(GET_TYPED, profile, key, type);
            return castOptional(value, type);
        }

        if (GET != null) {
            Object value = invoke(GET, profile, key);
            return castOptional(value, type);
        }

        Map<String, Object> data = pluginData(profile);
        if (data == null) {
            return null;
        }
        Object value = data.get(key);
        return type.isInstance(value) ? type.cast(value) : null;
    }

    public static <T> T getOrCreate(
            TridentProfile profile,
            String key,
            Class<T> type,
            Supplier<T> supplier
    ) {
        if (profile == null || key == null || type == null || supplier == null) {
            return null;
        }

        if (GET_OR_CREATE != null) {
            Object value = invoke(GET_OR_CREATE, profile, key, supplier);
            return castOptional(value, type);
        }

        T existing = get(profile, key, type);
        if (existing != null) {
            return existing;
        }

        T created = supplier.get();
        if (created == null) {
            return null;
        }

        if (SET != null) {
            invoke(SET, profile, key, created);
        } else if (PUT != null) {
            invoke(PUT, profile, key, created);
        }

        return created;
    }

    public static void put(
            TridentProfile profile,
            String key,
            Object value
    ) {
        if (profile == null || key == null) {
            return;
        }

        if (SET != null) {
            invoke(SET, profile, key, value);
            return;
        }

        if (PUT != null) {
            invoke(PUT, profile, key, value);
            return;
        }

        Map<String, Object> data = pluginData(profile);
        if (data != null) {
            data.put(key, value);
        }
    }

    private static Map<String, Object> pluginData(TridentProfile profile) {
        if (PLUGIN_DATA == null) {
            return null;
        }
        Object value = invoke(PLUGIN_DATA, profile);
        if (value instanceof Map<?, ?> map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> casted = (Map<String, Object>) map;
            return casted;
        }
        return null;
    }

    private static <T> T castOptional(Object value, Class<T> type) {
        if (value instanceof Optional<?> optional) {
            Object resolved = optional.orElse(null);
            return type.isInstance(resolved) ? type.cast(resolved) : null;
        }
        return type.isInstance(value) ? type.cast(value) : null;
    }

    private static Method findMethod(
            Class<?> target,
            String name,
            Class<?>... parameters
    ) {
        try {
            return target.getMethod(name, parameters);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private static Object invoke(
            Method method,
            Object target,
            Object... args
    ) {
        try {
            return method.invoke(target, args);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }
}
