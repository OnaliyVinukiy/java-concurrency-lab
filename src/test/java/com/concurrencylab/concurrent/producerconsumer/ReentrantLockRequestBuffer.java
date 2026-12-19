
package com.concurrencylab.concurrent.producerconsumer;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class ReentrantLockRequestBuffer<T> implements RequestBuffer<T> {

    private final Queue<T> queue;
    private final int capacity;

    private final ReentrantLock lock;
    private final Condition notFull;
    private final Condition notEmpty;

    private boolean shutdown;

    public ReentrantLockRequestBuffer(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Buffer capacity must be positive");
        }

        this.capacity = capacity;
        this.queue = new ArrayDeque<>();

        this.lock = new ReentrantLock(true);

        this.notFull = lock.newCondition();
        this.notEmpty = lock.newCondition();

        this.shutdown = false;
    }

    @Override
    public void put(T item) throws InterruptedException {

        Objects.requireNonNull(item, "Item cannot be null");

        lock.lockInterruptibly();

        try {

            while (queue.size() == capacity && !shutdown) {
                notFull.await();
            }

            if (shutdown) {
                throw new IllegalStateException(
                        "Cannot add items to a shutdown buffer");
            }

            queue.add(item);

            notEmpty.signalAll();

        } finally {
            lock.unlock();
        }
    }

    @Override
    public T take() throws InterruptedException {

        lock.lockInterruptibly();

        try {

            while (queue.isEmpty() && !shutdown) {
                notEmpty.await();
            }

            if (queue.isEmpty()) {
                return null;
            }

            T item = queue.remove();

            notFull.signalAll();

            return item;

        } finally {
            lock.unlock();
        }
    }

    @Override
    public void shutdown() {

        lock.lock();

        try {

            shutdown = true;

            // Wake all waiting producers and consumers
            notFull.signalAll();
            notEmpty.signalAll();

        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean isShutdown() {

        lock.lock();

        try {
            return shutdown;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public int size() {

        lock.lock();

        try {
            return queue.size();
        } finally {
            lock.unlock();
        }
    }
}
