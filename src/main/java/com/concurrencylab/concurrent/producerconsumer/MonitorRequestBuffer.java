
package com.concurrencylab.concurrent.producerconsumer;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;

public class MonitorRequestBuffer<T> implements RequestBuffer<T> {

    private final Queue<T> queue;
    private final int capacity;

    private boolean shutdown;

    public MonitorRequestBuffer(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Buffer capacity must be positive");
        }

        this.capacity = capacity;
        this.queue = new ArrayDeque<>();
        this.shutdown = false;
    }

    @Override
    public synchronized void put(T item)
            throws InterruptedException {

        Objects.requireNonNull(item, "Item cannot be null");

        while (queue.size() == capacity && !shutdown) {
            wait();
        }

        if (shutdown) {
            throw new IllegalStateException(
                    "Cannot add items to a shutdown buffer");
        }

        queue.add(item);

        notifyAll();
    }

    @Override
    public synchronized T take()
            throws InterruptedException {

        while (queue.isEmpty() && !shutdown) {
            wait();
        }

        if (queue.isEmpty()) {
            return null;
        }

        T item = queue.remove();

        notifyAll();

        return item;
    }

    @Override
    public synchronized void shutdown() {
        shutdown = true;
        notifyAll();
    }

    @Override
    public synchronized boolean isShutdown() {
        return shutdown;
    }

    @Override
    public synchronized int size() {
        return queue.size();
    }
}
