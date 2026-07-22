package me.mork.backpack.state;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class BackpackPageState {

    private final Set<Integer> unlockedPages = new HashSet<>();

    public boolean isUnlocked(int page) {
        return page >= 1 && unlockedPages.contains(page);
    }

    public void unlock(int page) {
        if (page < 1) {
            throw new IllegalArgumentException(
                    "Page number must be >= 1"
            );
        }
        unlockedPages.add(page);
    }

    /**
     * Returns an immutable view of unlocked pages.
     */
    public Set<Integer> getAll() {
        return Collections.unmodifiableSet(unlockedPages);
    }
    public void remove(int page) {
        if (page < 1) return;
        unlockedPages.remove(page);
    }

    public void clear() {
        unlockedPages.clear();
    }

}
