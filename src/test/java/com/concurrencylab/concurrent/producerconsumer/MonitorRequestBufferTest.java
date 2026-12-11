
package com.concurrencylab.concurrent.producerconsumer;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MonitorRequestBufferTest {

    @Test
    void shouldAddAndRemoveItemsInFifoOrder() throws InterruptedException {

        MonitorRequestBuffer<String> buffer = new MonitorRequestBuffer<>(2);

        buffer.put("Request-1");
        buffer.put("Request-2");

        assertEquals("Request-1", buffer.take());
        assertEquals("Request-2", buffer.take());

        assertEquals(0, buffer.size());
    }

    @Test
    void producerShouldWaitWhenBufferIsFull() throws InterruptedException {

        MonitorRequestBuffer<String> buffer = new MonitorRequestBuffer<>(1);

        buffer.put("Request-1");

        CountDownLatch producerStarted = new CountDownLatch(1);
        CountDownLatch producerCompleted = new CountDownLatch(1);

        Thread producer = new Thread(() -> {
            try {
                producerStarted.countDown();
                buffer.put("Request-2");
                producerCompleted.countDown();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        producer.start();

        assertTrue(producerStarted.await(1, TimeUnit.SECONDS));

        // The producer should remain blocked while the buffer is full
        assertFalse(producerCompleted.await(200, TimeUnit.MILLISECONDS));

        assertEquals("Request-1", buffer.take());

        // Removing an item should allow the producer to continue
        assertTrue(producerCompleted.await(1, TimeUnit.SECONDS));

        assertEquals("Request-2", buffer.take());

        producer.join(1000);
        assertFalse(producer.isAlive());
    }

    @Test
    void consumerShouldWaitWhenBufferIsEmpty() throws InterruptedException {

        MonitorRequestBuffer<String> buffer = new MonitorRequestBuffer<>(2);

        CountDownLatch consumerStarted = new CountDownLatch(1);
        AtomicReference<String> result = new AtomicReference<>();

        Thread consumer = new Thread(() -> {
            try {
                consumerStarted.countDown();
                result.set(buffer.take());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        consumer.start();

        assertTrue(consumerStarted.await(1, TimeUnit.SECONDS));

        // Give the consumer time to enter take() and wait()
        Thread.sleep(200);

        assertTrue(consumer.isAlive());

        buffer.put("Request-1");

        consumer.join(1000);

        assertFalse(consumer.isAlive());
        assertEquals("Request-1", result.get());
    }

    @Test
    void shouldRejectItemsAfterShutdown() {

        MonitorRequestBuffer<String> buffer = new MonitorRequestBuffer<>(2);

        buffer.shutdown();

        assertTrue(buffer.isShutdown());

        assertThrows(
                IllegalStateException.class,
                () -> buffer.put("Request-1"));
    }

    @Test
    void shouldDrainExistingItemsAfterShutdown() throws InterruptedException {

        MonitorRequestBuffer<String> buffer = new MonitorRequestBuffer<>(2);

        buffer.put("Request-1");
        buffer.put("Request-2");

        buffer.shutdown();

        assertEquals("Request-1", buffer.take());
        assertEquals("Request-2", buffer.take());

        assertNull(buffer.take());
    }

    @Test
    void shouldWakeWaitingConsumerDuringShutdown() throws InterruptedException {

        MonitorRequestBuffer<String> buffer = new MonitorRequestBuffer<>(2);

        AtomicReference<String> result = new AtomicReference<>("NOT_FINISHED");

        Thread consumer = new Thread(() -> {
            try {
                result.set(buffer.take());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        consumer.start();

        Thread.sleep(200);

        buffer.shutdown();

        consumer.join(1000);

        assertFalse(consumer.isAlive());
        assertNull(result.get());
    }

    @Test
    void shouldRejectInvalidBufferCapacity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new MonitorRequestBuffer<String>(0));
    }
}
