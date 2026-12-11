package com.concurrencylab.concurrent.producerconsumer;

public interface RequestBuffer<T> {

    void put(T item) throws InterruptedException;

    T take() throws InterruptedException;

    void shutdown();

    boolean isShutdown();

    int size();
}
