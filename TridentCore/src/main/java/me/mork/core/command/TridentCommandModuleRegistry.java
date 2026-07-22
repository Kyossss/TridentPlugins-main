package me.mork.core.command;

import me.mork.core.api.command.TridentCommandModule;
import me.mork.core.service.TridentService;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TridentCommandModuleRegistry implements TridentService {

    private final Map<String, TridentCommandModule> modules = new ConcurrentHashMap<>();

    public void register(TridentCommandModule module) {
        if (module == null) {
            return;
        }
        modules.put(normalize(module.name()), module);
    }

    public void unregister(String name) {
        if (name == null) {
            return;
        }
        modules.remove(normalize(name));
    }

    public void unregister(TridentCommandModule module) {
        if (module == null) {
            return;
        }
        unregister(module.name());
    }

    public TridentCommandModule get(String name) {
        if (name == null) {
            return null;
        }
        return modules.get(normalize(name));
    }

    public Collection<TridentCommandModule> all() {
        return Collections.unmodifiableCollection(modules.values());
    }

    private String normalize(String name) {
        return name.toLowerCase(java.util.Locale.ROOT);
    }
}
