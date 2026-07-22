package com.trident.lands.performance;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Collects frequent writes and flushes them in batches.
 */
public final class DebouncedWriteQueue<T> {

    private final ConcurrentLinkedQueue<T> queue = new ConcurrentLinkedQueue<>();
    private final Consumer<List<T>> sink;

    public DebouncedWriteQueue(ScheduledExecutorService scheduler, Consumer<List<T>> sink, long intervalMs) {
        this.sink = sink;
        scheduler.scheduleAtFixedRate(this::flush, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
    }

    public void submit(T value) {
        queue.add(value);
    }

    public synchronized void flush() {
        if (queue.isEmpty()) {
            return;
        }
        List<T> batch = new ArrayList<>();
        T value;
        while ((value = queue.poll()) != null) {
            batch.add(value);
        }
        if (!batch.isEmpty()) {
            sink.accept(batch);
        }
    }
}
