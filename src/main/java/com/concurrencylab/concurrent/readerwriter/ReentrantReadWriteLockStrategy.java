
package com.concurrencylab.concurrent.readerwriter;

import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

public class ReentrantReadWriteLockStrategy
        implements EnrollmentReadWriteStrategy {

    private final ReentrantReadWriteLock lock;

    public ReentrantReadWriteLockStrategy() {
        this.lock = new ReentrantReadWriteLock(true);
    }

    @Override
    public <T> T read(Supplier<T> operation) {

        lock.readLock().lock();

        try {
            return operation.get();

        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public <T> T write(Supplier<T> operation) {

        lock.writeLock().lock();

        try {
            return operation.get();

        } finally {
            lock.writeLock().unlock();
        }
    }
}
